package com.gateway.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.entity.CustomOAuthProvider;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.*;

public class GenericOAuthProvider implements OAuthProvider {

    private final CustomOAuthProvider config;
    private final String redirectUri;
    private final RestTemplate restTemplate = new RestTemplate();
    private static final ObjectMapper mapper = new ObjectMapper();

    public GenericOAuthProvider(CustomOAuthProvider config, String serverAddress) {
        this.config = config;
        this.redirectUri = serverAddress.replaceAll("/+$", "") + "/oauth/callback/" + config.getSlug();
    }

    @Override
    public String getName() {
        return config.getName();
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(config.getEnabled());
    }

    @Override
    public String getAuthorizationUrl(String state, String redirectUriOverride) {
        String uri = redirectUriOverride != null && !redirectUriOverride.isBlank() ? redirectUriOverride : this.redirectUri;
        String scopes = config.getScopes() != null ? config.getScopes() : "read:user";
        return config.getAuthorizationEndpoint() + "?client_id=" + config.getClientId()
                + "&redirect_uri=" + uri
                + "&scope=" + scopes
                + "&response_type=code"
                + "&state=" + state;
    }

    @Override
    public OAuthToken exchangeToken(String code, String redirectUriOverride) {
        String uri = redirectUriOverride != null && !redirectUriOverride.isBlank() ? redirectUriOverride : this.redirectUri;

        int authStyle = config.getAuthStyle() != null ? config.getAuthStyle() : 1;
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<?> request;
        if (authStyle == 2) {
            // Basic Auth header style
            String credentials = config.getClientId() + ":" + config.getClientSecret();
            String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
            headers.set("Authorization", "Basic " + encoded);
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "authorization_code");
            body.add("code", code);
            body.add("redirect_uri", uri);
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            request = new HttpEntity<>(body, headers);
        } else {
            // Params style (default)
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "authorization_code");
            body.add("code", code);
            body.add("redirect_uri", uri);
            body.add("client_id", config.getClientId());
            body.add("client_secret", config.getClientSecret());
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            request = new HttpEntity<>(body, headers);
        }

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(config.getTokenEndpoint(), request, Map.class);
            Map<String, Object> body = response.getBody();
            if (body == null || body.get("access_token") == null) {
                throw new RuntimeException("Empty token response");
            }
            if (body.get("error") != null) {
                throw new RuntimeException("Token error: " + body.get("error_description"));
            }
            OAuthToken token = new OAuthToken();
            token.setAccessToken((String) body.get("access_token"));
            token.setTokenType((String) body.get("token_type"));
            token.setScope((String) body.get("scope"));
            token.setRefreshToken((String) body.get("refresh_token"));
            if (body.get("expires_in") instanceof Integer exp) token.setExpiresIn(exp);
            return token;
        } catch (Exception e) {
            // Fallback: try to parse as form-urlencoded
            try {
                MultiValueMap<String, String> formBody = new LinkedMultiValueMap<>();
                formBody.add("grant_type", "authorization_code");
                formBody.add("code", code);
                formBody.add("redirect_uri", uri);
                formBody.add("client_id", config.getClientId());
                formBody.add("client_secret", config.getClientSecret());
                HttpHeaders fHeaders = new HttpHeaders();
                fHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
                fHeaders.setAccept(List.of(MediaType.TEXT_PLAIN, MediaType.APPLICATION_FORM_URLENCODED));
                HttpEntity<MultiValueMap<String, String>> fReq = new HttpEntity<>(formBody, fHeaders);
                ResponseEntity<String> fResp = restTemplate.postForEntity(config.getTokenEndpoint(), fReq, String.class);
                String fBody = fResp.getBody();
                if (fBody != null) {
                    Map<String, String> params = new LinkedHashMap<>();
                    for (String pair : fBody.split("&")) {
                        String[] kv = pair.split("=", 2);
                        if (kv.length == 2) params.put(kv[0], java.net.URLDecoder.decode(kv[1], "UTF-8"));
                    }
                    if (params.containsKey("access_token")) {
                        OAuthToken token = new OAuthToken();
                        token.setAccessToken(params.get("access_token"));
                        token.setTokenType(params.get("token_type"));
                        token.setScope(params.get("scope"));
                        return token;
                    }
                }
            } catch (Exception ignored) {}
            throw new RuntimeException("Failed to exchange token: " + e.getMessage());
        }
    }

    @Override
    public OAuthUser getUserInfo(OAuthToken token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token.getAccessToken());
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> response = restTemplate.exchange(
                config.getUserInfoEndpoint(), HttpMethod.GET, request, String.class);

        if (response.getBody() == null) {
            throw new RuntimeException("Empty user info response");
        }

        try {
            JsonNode root = mapper.readTree(response.getBody());

            String userId = extractField(root, config.getUserIdField());
            String username = extractField(root, config.getUsernameField());
            String displayName = extractField(root, config.getDisplayNameField());
            String email = extractField(root, config.getEmailField());

            if (userId == null || userId.isEmpty()) {
                throw new RuntimeException("User ID field '" + config.getUserIdField() + "' not found in response");
            }

            // Evaluate access policy if configured
            String policy = config.getAccessPolicy();
            if (policy != null && !policy.isBlank()) {
                if (!evaluateAccessPolicy(root, policy)) {
                    throw new RuntimeException(config.getAccessDeniedMessage() != null
                            ? config.getAccessDeniedMessage()
                            : "Access denied: you do not meet this provider's access requirements");
                }
            }

            return OAuthUser.builder()
                    .providerUserId(userId)
                    .username(username)
                    .displayName(displayName)
                    .email(email)
                    .build();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse user info: " + e.getMessage());
        }
    }

    @Override
    public String getProviderIdField() {
        return null; // Custom providers use user_oauth_bindings table instead
    }

    public Long getProviderId() {
        return config.getId();
    }

    public String getSlug() {
        return config.getSlug();
    }

    private String extractField(JsonNode root, String fieldPath) {
        if (fieldPath == null || fieldPath.isBlank()) return null;
        String[] parts = fieldPath.split("\\.");
        JsonNode current = root;
        for (String part : parts) {
            if (current == null) return null;
            if (current.isArray() && current.size() > 0) {
                current = current.get(0);
            }
            current = current.get(part);
        }
        if (current == null || current.isNull()) return null;
        if (current.isTextual()) return current.asText();
        if (current.isNumber()) {
            // Format without decimal for integers
            double d = current.asDouble();
            if (d == Math.floor(d) && !Double.isInfinite(d)) {
                return String.valueOf((long) d);
            }
            return String.valueOf(d);
        }
        return current.asText();
    }

    @SuppressWarnings("unchecked")
    private boolean evaluateAccessPolicy(JsonNode userInfo, String policyJson) {
        try {
            Map<String, Object> policy = mapper.readValue(policyJson, Map.class);
            return evaluatePolicyGroup(userInfo, policy);
        } catch (Exception e) {
            return true; // If policy is invalid, allow access
        }
    }

    private boolean evaluatePolicyGroup(JsonNode userInfo, Map<String, Object> group) {
        String logic = (String) group.getOrDefault("logic", "and");
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) group.get("conditions");
        List<Map<String, Object>> groups = (List<Map<String, Object>>) group.get("groups");

        boolean hasAny = (conditions != null && !conditions.isEmpty()) || (groups != null && !groups.isEmpty());
        if (!hasAny) return true;

        if ("or".equalsIgnoreCase(logic)) {
            if (conditions != null) {
                for (Map<String, Object> cond : conditions) {
                    if (evaluateCondition(userInfo, cond)) return true;
                }
            }
            if (groups != null) {
                for (Map<String, Object> g : groups) {
                    if (evaluatePolicyGroup(userInfo, g)) return true;
                }
            }
            return false;
        } else {
            // AND logic
            if (conditions != null) {
                for (Map<String, Object> cond : conditions) {
                    if (!evaluateCondition(userInfo, cond)) return false;
                }
            }
            if (groups != null) {
                for (Map<String, Object> g : groups) {
                    if (!evaluatePolicyGroup(userInfo, g)) return false;
                }
            }
            return true;
        }
    }

    private boolean evaluateCondition(JsonNode userInfo, Map<String, Object> cond) {
        String field = (String) cond.get("field");
        String op = (String) cond.get("op");
        Object value = cond.get("value");

        if (field == null || op == null) return true;

        String fieldValue = extractField(userInfo, field);

        switch (op.toLowerCase()) {
            case "exists": return fieldValue != null;
            case "not_exists": return fieldValue == null;
            case "eq": return Objects.equals(fieldValue, String.valueOf(value));
            case "ne": return !Objects.equals(fieldValue, String.valueOf(value));
            case "contains": return fieldValue != null && value != null && fieldValue.contains(String.valueOf(value));
            case "not_contains": return fieldValue == null || value == null || !fieldValue.contains(String.valueOf(value));
            case "in":
                if (value instanceof List) {
                    for (Object item : (List<?>) value) {
                        if (Objects.equals(fieldValue, String.valueOf(item))) return true;
                    }
                }
                return false;
            case "not_in":
                if (value instanceof List) {
                    for (Object item : (List<?>) value) {
                        if (Objects.equals(fieldValue, String.valueOf(item))) return false;
                    }
                }
                return true;
            default: return true;
        }
    }
}
