package com.gateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.entity.Channel;
import com.gateway.entity.Log;
import com.gateway.entity.Token;
import com.gateway.entity.User;
import com.gateway.relay.adaptor.Adaptor;
import com.gateway.relay.adaptor.claude.ClaudeAdaptor;
import com.gateway.relay.adaptor.deepseek.DeepSeekAdaptor;
import com.gateway.relay.adaptor.gemini.GeminiAdaptor;
import com.gateway.relay.adaptor.ollama.OllamaAdaptor;
import com.gateway.relay.adaptor.openai.OpenAiAdaptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class RelayService {

    private static final Logger log = LoggerFactory.getLogger(RelayService.class);

    private static final int MAX_FAILURES = 3;          // failures before auto-ban
    private static final long BAN_COOLDOWN_MS = 120_000; // 2 min before re-enable attempt

    private final ChannelService channelService;
    private final LogService logService;
    private final PricingService pricingService;
    private final RateLimitService rateLimitService;
    private final TokenService tokenService;
    private final UserService userService;
    private final OpenAiAdaptor openAiAdaptor;
    private final ClaudeAdaptor claudeAdaptor;
    private final GeminiAdaptor geminiAdaptor;
    private final DeepSeekAdaptor deepSeekAdaptor;
    private final OllamaAdaptor ollamaAdaptor;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // In-memory failure tracking: channelId -> failure count
    private final Map<Long, Integer> failureCounts = new ConcurrentHashMap<>();
    private final Map<Long, Long> banTimestamps = new ConcurrentHashMap<>();

    public RelayService(ChannelService channelService, LogService logService,
                        PricingService pricingService, RateLimitService rateLimitService,
                        TokenService tokenService, UserService userService,
                        OpenAiAdaptor openAiAdaptor, ClaudeAdaptor claudeAdaptor,
                        GeminiAdaptor geminiAdaptor, DeepSeekAdaptor deepSeekAdaptor,
                        OllamaAdaptor ollamaAdaptor, ObjectMapper objectMapper) {
        this.channelService = channelService;
        this.logService = logService;
        this.pricingService = pricingService;
        this.rateLimitService = rateLimitService;
        this.tokenService = tokenService;
        this.userService = userService;
        this.openAiAdaptor = openAiAdaptor;
        this.claudeAdaptor = claudeAdaptor;
        this.geminiAdaptor = geminiAdaptor;
        this.deepSeekAdaptor = deepSeekAdaptor;
        this.ollamaAdaptor = ollamaAdaptor;
        this.restTemplate = new RestTemplate();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setBufferRequestBody(false);
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(30000);
        this.restTemplate.setRequestFactory(factory);
        this.objectMapper = objectMapper;
    }

    /**
     * Check token-level access controls: rate limit, model restrictions, IP whitelist.
     * Returns null if all checks pass, or an error ResponseEntity if blocked.
     */
    private ResponseEntity<String> checkTokenAccess(Token token, String modelName, String ip) {
        // Rate limit
        if (!rateLimitService.allow(token.getId())) {
            return ResponseEntity.status(429)
                .body("{\"error\":{\"message\":\"Rate limit exceeded\"}}");
        }
        // Model restrictions
        if (Boolean.TRUE.equals(token.getModelLimitsEnabled()) && token.getModelLimits() != null) {
            String allowed = token.getModelLimits().trim();
            if (!allowed.isBlank()) {
                boolean found = false;
                for (String m : allowed.split(",")) {
                    if (m.trim().equalsIgnoreCase(modelName)) { found = true; break; }
                }
                if (!found) {
                    return ResponseEntity.status(403)
                        .body("{\"error\":{\"message\":\"Model '" + modelName + "' not allowed for this token\"}}");
                }
            }
        }
        // IP whitelist
        if (token.getAllowIps() != null && !token.getAllowIps().isBlank()) {
            String allowIps = token.getAllowIps().trim();
            boolean ipOk = false;
            for (String allowedIp : allowIps.split(",")) {
                if (allowedIp.trim().equals(ip)) { ipOk = true; break; }
            }
            if (!ipOk) {
                return ResponseEntity.status(403)
                    .body("{\"error\":{\"message\":\"IP not in allowlist\"}}");
            }
        }
        return null; // all checks passed
    }

    /**
     * Relay a chat completion request with failover across candidate channels.
     */
    @SuppressWarnings("unchecked")
    public ResponseEntity<String> relayChatCompletion(Map<String, Object> requestBody,
                                                       Token token, User user, String ip) {
        String modelName = (String) requestBody.getOrDefault("model", "gpt-3.5-turbo");

        // Token-level access checks
        ResponseEntity<String> blocked = checkTokenAccess(token, modelName, ip);
        if (blocked != null) return blocked;

        List<Channel> candidates = getCandidates(modelName);
        if (candidates.isEmpty()) {
            return ResponseEntity.status(503)
                .body("{\"error\":{\"message\":\"No available channel\"}}");
        }
        if (!token.getUnlimitedQuota() && token.getRemainQuota() <= 0) {
            return ResponseEntity.status(429)
                .body("{\"error\":{\"message\":\"Token quota exceeded\"}}");
        }

        // Try each candidate in priority order until one succeeds
        Exception lastError = null;
        for (Channel channel : candidates) {
            try {
                ResponseEntity<String> result = tryChannel(channel, requestBody);
                recordSuccess(channel);
                int useTime = extractUseTime(channel);
                recordConsumption(token, user, channel, requestBody, result, useTime, ip);
                return result;
            } catch (Exception e) {
                log.warn("Channel {} (id={}) failed: {}", channel.getName(), channel.getId(), e.getMessage());
                lastError = e;
                recordFailure(channel);
            }
        }

        log.error("All {} channels exhausted. Last error: {}",
            candidates.size(), lastError != null ? lastError.getMessage() : "unknown");
        return ResponseEntity.status(502)
            .body("{\"error\":{\"message\":\"All channels exhausted\"}}");
    }

    /**
     * Stream relay with failover.
     */
    public void relayChatCompletionStream(Map<String, Object> requestBody,
                                          Token token, User user, String ip,
                                          OutputStream out) {
        String modelName = (String) requestBody.getOrDefault("model", "gpt-3.5-turbo");

        // Token-level access checks
        ResponseEntity<String> blocked = checkTokenAccess(token, modelName, ip);
        if (blocked != null) {
            String msg = blocked.getBody();
            writeSseError(out, msg != null ? msg.replace("\"", "\\\"") : "Access denied");
            return;
        }

        List<Channel> candidates = getCandidates(modelName);
        if (candidates.isEmpty()) {
            writeSseError(out, "No available channel");
            return;
        }

        Exception lastError = null;
        for (Channel channel : candidates) {
            try {
                tryStreamChannel(channel, requestBody, out);
                recordSuccess(channel);
                return;
            } catch (Exception e) {
                log.warn("Stream channel {} (id={}) failed: {}", channel.getName(), channel.getId(), e.getMessage());
                lastError = e;
                recordFailure(channel);
            }
        }

        writeSseError(out, "All channels exhausted: " +
            (lastError != null ? lastError.getMessage() : "unknown"));
    }

    // --- channel selection ---

    private List<Channel> getCandidates(String modelName) {
        List<Channel> channels = channelService.listEnabled();

        // Filter channels that support this model
        List<Channel> candidates = channels.stream()
            .filter(c -> supportsModel(c, modelName))
            .toList();

        if (candidates.isEmpty()) {
            candidates = channels; // fallback to all enabled
        }
        if (candidates.isEmpty()) {
            return List.of();
        }

        // Sort: higher priority first, then higher weight
        return candidates.stream()
            .sorted(Comparator
                .comparingLong(Channel::getPriority).reversed()
                .thenComparingInt(Channel::getWeight).reversed())
            .toList();
    }

    private boolean supportsModel(Channel channel, String modelName) {
        if (channel.getModels() == null || channel.getModels().isBlank()) {
            return true;
        }
        for (String m : channel.getModels().split(",")) {
            if (m.trim().equalsIgnoreCase(modelName)) return true;
        }
        return false;
    }

    // --- channel failover ---

    private ResponseEntity<String> tryChannel(Channel channel, Map<String, Object> requestBody) {
        Adaptor adaptor = getAdaptor(channel.getType());
        String url = adaptor.getRequestUrl(channel, "/v1/chat/completions");
        HttpHeaders headers = new HttpHeaders();
        adaptor.setupRequestHeaders(headers, channel);
        Map<String, Object> convertedBody = adaptor.convertRequest(requestBody, channel);

        // Track timing
        long startTime = System.currentTimeMillis();
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(convertedBody, headers);
        ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        int useTime = (int) (System.currentTimeMillis() - startTime);

        // Store response time on channel for monitoring
        channel.setResponseTime((channel.getResponseTime() + useTime) / 2);
        channel.setTestedAt(System.currentTimeMillis());
        channelService.update(channel);

        return resp;
    }

    private void tryStreamChannel(Channel channel, Map<String, Object> requestBody,
                                   OutputStream out) {
        Adaptor adaptor = getAdaptor(channel.getType());
        String url = adaptor.getRequestUrl(channel, "/v1/chat/completions");

        HttpHeaders headers = new HttpHeaders();
        adaptor.setupRequestHeaders(headers, channel);
        Map<String, Object> convertedBody = adaptor.convertRequest(requestBody, channel);
        convertedBody.put("stream", true);

        long startTime = System.currentTimeMillis();
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(convertedBody, headers);
        restTemplate.execute(url, HttpMethod.POST,
            request -> {
                request.getHeaders().putAll(entity.getHeaders());
                byte[] bodyBytes = objectMapper.writeValueAsBytes(entity.getBody());
                request.getBody().write(bodyBytes);
                request.getBody().flush();
            },
            clientHttpResponse -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(clientHttpResponse.getBody(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("data: ")) {
                            out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
                            out.flush();
                        } else if (line.isEmpty()) {
                            out.write("\n".getBytes(StandardCharsets.UTF_8));
                        }
                    }
                }
                out.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
                out.flush();
                return null;
            });

        int useTime = (int) (System.currentTimeMillis() - startTime);
        channel.setResponseTime((channel.getResponseTime() + useTime) / 2);
        channel.setTestedAt(System.currentTimeMillis());
        channelService.update(channel);
    }

    // --- failure tracking & auto-ban ---

    private void recordSuccess(Channel channel) {
        failureCounts.remove(channel.getId());
        banTimestamps.remove(channel.getId());
    }

    private void recordFailure(Channel channel) {
        int count = failureCounts.merge(channel.getId(), 1, Integer::sum);
        log.info("Channel {} failure count: {}/{}", channel.getName(), count, MAX_FAILURES);

        if (count >= MAX_FAILURES && channel.getAutoBan() == 1) {
            channel.setStatus(2); // disabled
            channelService.update(channel);
            banTimestamps.put(channel.getId(), System.currentTimeMillis());
            failureCounts.remove(channel.getId());
            log.warn("Channel {} (id={}) auto-banned after {} consecutive failures",
                channel.getName(), channel.getId(), count);
        }
    }

    // --- health check (called by scheduler) ---

    public int healthCheck() {
        long now = System.currentTimeMillis();
        int recovered = 0;

        for (Map.Entry<Long, Long> entry : banTimestamps.entrySet()) {
            if (now - entry.getValue() >= BAN_COOLDOWN_MS) {
                Long channelId = entry.getKey();
                Channel channel = channelService.findById(channelId).orElse(null);
                if (channel != null && channel.getStatus() == 2) {
                    // Try a quick test
                    boolean ok = quickTest(channel);
                    if (ok) {
                        channel.setStatus(1);
                        channelService.update(channel);
                        banTimestamps.remove(channelId);
                        log.info("Channel {} (id={}) recovered, re-enabled", channel.getName(), channelId);
                        recovered++;
                    } else {
                        banTimestamps.put(channelId, now); // reset cooldown
                        log.info("Channel {} (id={}) still unhealthy", channel.getName(), channelId);
                    }
                } else {
                    banTimestamps.remove(channelId);
                }
            }
        }
        return recovered;
    }

    private boolean quickTest(Channel channel) {
        String testModel = channel.getTestModel() != null ? channel.getTestModel() : "gpt-3.5-turbo";
        try {
            Adaptor adaptor = getAdaptor(channel.getType());
            String url = adaptor.getModelListUrl(channel);
            if (url == null || url.isBlank()) {
                url = adaptor.getRequestUrl(channel, "/v1/chat/completions");
            }
            // Lightweight: just check if endpoint responds
            HttpHeaders headers = new HttpHeaders();
            adaptor.setupRequestHeaders(headers, channel);
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // --- helpers ---

    private int extractUseTime(Channel channel) {
        return channel.getResponseTime() != null ? channel.getResponseTime() : 0;
    }

    private Adaptor getAdaptor(int channelType) {
        return switch (channelType) {
            case 4 -> ollamaAdaptor;
            case 14 -> claudeAdaptor;
            case 24 -> geminiAdaptor;
            case 43 -> deepSeekAdaptor;
            default -> openAiAdaptor;
        };
    }

    private void writeSseError(OutputStream out, String msg) {
        try {
            String escapedMsg = msg.replace("\"", "\\\"");
            out.write(("data: {\"error\":{\"message\":\"" + escapedMsg + "\"}}\n\n")
                .getBytes(StandardCharsets.UTF_8));
            out.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (IOException ignored) {}
    }

    // --- consumption recording ---

    private void recordConsumption(Token token, User user, Channel channel,
                                    Map<String, Object> requestBody,
                                    ResponseEntity<String> upstreamResp,
                                    int useTime, String ip) {
        try {
            JsonNode json = objectMapper.readTree(upstreamResp.getBody());
            JsonNode usage = json.path("usage");
            int promptTokens = usage.path("prompt_tokens").asInt();
            int completionTokens = usage.path("completion_tokens").asInt();

            String modelName = (String) requestBody.getOrDefault("model", "unknown");
            int cost = pricingService.calculateCost(modelName, promptTokens, completionTokens);

            Log lg = Log.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .tokenName(token.getName())
                .tokenId(token.getId())
                .modelName(modelName)
                .channelId(channel.getId())
                .channelName(channel.getName())
                .quota(cost)
                .promptTokens(promptTokens)
                .completionTokens(completionTokens)
                .useTime(useTime)
                .type(2)
                .isStream(false)
                .group(token.getGroup())
                .ip(ip)
                .build();
            logService.save(lg);

            if (!token.getUnlimitedQuota()) {
                token.setRemainQuota(token.getRemainQuota() - cost);
                token.setUsedQuota(token.getUsedQuota() + cost);
            }
            token.setAccessedAt(System.currentTimeMillis());
            tokenService.update(token);
            user.setUsedQuota(user.getUsedQuota() + cost);
            user.setRequestCount(user.getRequestCount() + 1);
            userService.update(user);
            channel.setUsedQuota(channel.getUsedQuota() + cost);
            channelService.update(channel);

        } catch (Exception e) {
            log.warn("Failed to record consumption: {}", e.getMessage());
        }
    }
}
