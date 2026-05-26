package com.gateway.oauth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
@ConfigurationProperties(prefix = "gateway.oauth.github")
public class GitHubOAuthProvider implements OAuthProvider {

    private boolean enabled;
    private String clientId;
    private String clientSecret;
    private String redirectUri = "";

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String getName() {
        return "GitHub";
    }

    @Override
    public boolean isEnabled() {
        return enabled && clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }

    @Override
    public String getAuthorizationUrl(String state, String redirectUri) {
        String uri = redirectUri != null && !redirectUri.isBlank() ? redirectUri : this.redirectUri;
        return "https://github.com/login/oauth/authorize?client_id=" + clientId
                + "&redirect_uri=" + uri
                + "&scope=read:user%20user:email"
                + "&state=" + state;
    }

    @Override
    public OAuthToken exchangeToken(String code, String redirectUri) {
        String uri = redirectUri != null && !redirectUri.isBlank() ? redirectUri : this.redirectUri;
        Map<String, String> body = Map.of(
                "client_id", clientId,
                "client_secret", clientSecret,
                "code", code,
                "redirect_uri", uri
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(
                "https://github.com/login/oauth/access_token", request, Map.class);

        if (response.getBody() == null || response.getBody().get("access_token") == null) {
            throw new RuntimeException("Failed to exchange GitHub OAuth token");
        }

        OAuthToken token = new OAuthToken();
        token.setAccessToken((String) response.getBody().get("access_token"));
        token.setTokenType((String) response.getBody().get("token_type"));
        token.setScope((String) response.getBody().get("scope"));
        return token;
    }

    @Override
    public OAuthUser getUserInfo(OAuthToken token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token.getAccessToken());
        headers.set("User-Agent", "api-gateway");

        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<Map> response = restTemplate.exchange(
                "https://api.github.com/user", HttpMethod.GET, request, Map.class);

        if (response.getBody() == null || response.getBody().get("id") == null) {
            throw new RuntimeException("Failed to get GitHub user info");
        }

        Map<String, Object> body = response.getBody();
        Object idObj = body.get("id");
        String idStr = idObj instanceof Integer ? String.valueOf(idObj) : idObj.toString();

        return OAuthUser.builder()
                .providerUserId(idStr)
                .username((String) body.get("login"))
                .displayName((String) body.get("name"))
                .email((String) body.get("email"))
                .build();
    }

    @Override
    public String getProviderIdField() {
        return "githubId";
    }

    // Setters for @ConfigurationProperties
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    public void setRedirectUri(String redirectUri) { this.redirectUri = redirectUri; }
}
