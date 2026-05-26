package com.gateway.relay.adaptor.claude;

import com.gateway.entity.Channel;
import com.gateway.relay.adaptor.Adaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ClaudeAdaptor implements Adaptor {

    @Override
    public String getRequestUrl(Channel channel, String path) {
        String baseUrl = channel.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.anthropic.com";
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        // Map OpenAI-style path to Anthropic
        if ("/v1/chat/completions".equals(path)) {
            return baseUrl + "/v1/messages";
        }
        return baseUrl + path;
    }

    @Override
    public void setupRequestHeaders(HttpHeaders headers, Channel channel) {
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", channel.getKey());
        headers.set("anthropic-version", "2023-06-01");
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> convertRequest(Map<String, Object> requestBody, Channel channel) {
        // Convert OpenAI format to Anthropic Messages format
        Map<String, Object> converted = new LinkedHashMap<>();

        converted.put("model", requestBody.getOrDefault("model", "claude-3-haiku-20240307"));

        if (requestBody.containsKey("max_tokens")) {
            converted.put("max_tokens", requestBody.get("max_tokens"));
        } else {
            converted.put("max_tokens", 4096);
        }

        // Convert messages array
        List<Map<String, Object>> messages = (List<Map<String, Object>>) requestBody.get("messages");
        if (messages != null) {
            List<Map<String, Object>> anthropicMessages = new ArrayList<>();
            for (Map<String, Object> msg : messages) {
                Map<String, Object> convertedMsg = new LinkedHashMap<>();
                String role = (String) msg.get("role");
                if ("system".equals(role)) {
                    // Anthropic uses top-level "system" field
                    Object content = msg.get("content");
                    if (content instanceof String) {
                        converted.put("system", content);
                    } else if (content instanceof List) {
                        // Extract text from content array
                        List<Map<String, Object>> contentParts = (List<Map<String, Object>>) content;
                        for (Map<String, Object> part : contentParts) {
                            if ("text".equals(part.get("type"))) {
                                converted.put("system", part.get("text"));
                                break;
                            }
                        }
                    }
                    continue;
                }
                if ("assistant".equals(role)) {
                    convertedMsg.put("role", "assistant");
                } else {
                    convertedMsg.put("role", "user");
                }
                convertedMsg.put("content", msg.get("content"));
                anthropicMessages.add(convertedMsg);
            }
            converted.put("messages", anthropicMessages);
        }

        // Copy optional params
        if (requestBody.containsKey("temperature")) {
            converted.put("temperature", requestBody.get("temperature"));
        }
        if (requestBody.containsKey("top_p")) {
            converted.put("top_p", requestBody.get("top_p"));
        }
        if (requestBody.containsKey("stop")) {
            converted.put("stop_sequences", requestBody.get("stop"));
        }
        if (requestBody.containsKey("stream")) {
            converted.put("stream", requestBody.get("stream"));
        }

        return converted;
    }

    @Override
    public String getModelListUrl(Channel channel) {
        String baseUrl = channel.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.anthropic.com";
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/v1/models";
    }

    @Override
    public String getChannelType() {
        return "claude";
    }
}
