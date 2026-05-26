package com.gateway.controller.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.entity.CustomOAuthProvider;
import com.gateway.entity.User;
import com.gateway.entity.UserOAuthBinding;
import com.gateway.oauth.OAuthProviderRegistry;
import com.gateway.repository.CustomOAuthProviderRepository;
import com.gateway.repository.UserOAuthBindingRepository;
import com.gateway.dto.response.ApiResponse;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.net.URL;
import java.util.*;

@RestController
@RequestMapping("/api/admin/oauth")
public class CustomOAuthController {

    private final CustomOAuthProviderRepository repository;
    private final UserOAuthBindingRepository bindingRepository;
    private final OAuthProviderRegistry registry;
    private final RestTemplate restTemplate = new RestTemplate();
    private static final ObjectMapper mapper = new ObjectMapper();

    public CustomOAuthController(CustomOAuthProviderRepository repository,
                                  UserOAuthBindingRepository bindingRepository,
                                  OAuthProviderRegistry registry) {
        this.repository = repository;
        this.bindingRepository = bindingRepository;
        this.registry = registry;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        List<CustomOAuthProvider> providers = repository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (CustomOAuthProvider p : providers) {
            Map<String, Object> item = toMap(p);
            item.remove("clientSecret"); // Never expose secret
            result.add(item);
        }
        return ApiResponse.ok(result);
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable Long id) {
        CustomOAuthProvider p = repository.findById(id).orElse(null);
        if (p == null) return ApiResponse.fail("Provider not found");
        Map<String, Object> item = toMap(p);
        item.remove("clientSecret");
        return ApiResponse.ok(item);
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        String slug = (String) body.get("slug");
        if (slug == null || slug.isBlank()) return ApiResponse.fail("Slug is required");
        if (repository.existsBySlug(slug)) return ApiResponse.fail("Slug already taken");

        CustomOAuthProvider p = fromMap(body);
        p = repository.save(p);
        registry.registerOrUpdate(p);

        Map<String, Object> item = toMap(p);
        item.remove("clientSecret");
        return ApiResponse.ok(item);
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        CustomOAuthProvider p = repository.findById(id).orElse(null);
        if (p == null) return ApiResponse.fail("Provider not found");

        updateFromMap(p, body);
        p = repository.save(p);
        registry.registerOrUpdate(p);

        Map<String, Object> item = toMap(p);
        item.remove("clientSecret");
        return ApiResponse.ok(item);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        CustomOAuthProvider p = repository.findById(id).orElse(null);
        if (p == null) return ApiResponse.fail("Provider not found");

        long bindings = bindingRepository.countByProviderId(id);
        if (bindings > 0) return ApiResponse.fail("Cannot delete: provider has active user bindings");

        registry.unregister(p.getSlug());
        repository.deleteById(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/discovery")
    public ApiResponse<Map<String, Object>> fetchDiscovery(@RequestBody Map<String, String> body) {
        String wellKnownUrl = body.get("wellKnownUrl");
        String issuerUrl = body.get("issuerUrl");

        String targetUrl = wellKnownUrl;
        if ((targetUrl == null || targetUrl.isBlank()) && issuerUrl != null && !issuerUrl.isBlank()) {
            targetUrl = issuerUrl.replaceAll("/+$", "") + "/.well-known/openid-configuration";
        }
        if (targetUrl == null || targetUrl.isBlank()) {
            return ApiResponse.fail("Discovery URL or Issuer URL is required");
        }

        try {
            new URL(targetUrl); // Validate URL
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            HttpEntity<Void> request = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(targetUrl, HttpMethod.GET, request, String.class);

            Object discovery = mapper.readValue(response.getBody(), Object.class);
            return ApiResponse.ok(Map.of("wellKnownUrl", targetUrl, "discovery", discovery));
        } catch (Exception e) {
            return ApiResponse.fail("Failed to fetch discovery: " + e.getMessage());
        }
    }

    // User-facing: list custom OAuth providers for login buttons
    @GetMapping("/public")
    public ApiResponse<List<Map<String, Object>>> listPublic() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var p : registry.getAllProviders()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", p.getName());
            item.put("slug", p.getSlug());
            result.add(item);
        }
        return ApiResponse.ok(result);
    }

    // User-facing: get user's OAuth bindings
    @GetMapping("/bindings")
    public ApiResponse<List<Map<String, Object>>> getBindings(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        List<UserOAuthBinding> bindings = bindingRepository.findByUserId(user.getId());
        List<Map<String, Object>> result = new ArrayList<>();
        for (var b : bindings) {
            repository.findById(b.getProviderId()).ifPresent(provider -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("providerId", provider.getId());
                item.put("providerName", provider.getName());
                item.put("providerSlug", provider.getSlug());
                item.put("providerUserId", b.getProviderUserId());
                result.add(item);
            });
        }
        return ApiResponse.ok(result);
    }

    @DeleteMapping("/bindings/{providerId}")
    public ApiResponse<Void> unbind(@PathVariable Long providerId, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        bindingRepository.deleteByUserIdAndProviderId(user.getId(), providerId);
        return ApiResponse.ok(null);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toMap(CustomOAuthProvider p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("slug", p.getSlug());
        m.put("icon", p.getIcon());
        m.put("enabled", p.getEnabled());
        m.put("clientId", p.getClientId());
        m.put("clientSecret", p.getClientSecret());
        m.put("authorizationEndpoint", p.getAuthorizationEndpoint());
        m.put("tokenEndpoint", p.getTokenEndpoint());
        m.put("userInfoEndpoint", p.getUserInfoEndpoint());
        m.put("scopes", p.getScopes());
        m.put("userIdField", p.getUserIdField());
        m.put("usernameField", p.getUsernameField());
        m.put("displayNameField", p.getDisplayNameField());
        m.put("emailField", p.getEmailField());
        m.put("wellKnown", p.getWellKnown());
        m.put("authStyle", p.getAuthStyle());
        m.put("accessPolicy", p.getAccessPolicy());
        m.put("accessDeniedMessage", p.getAccessDeniedMessage());
        return m;
    }

    private CustomOAuthProvider fromMap(Map<String, Object> m) {
        CustomOAuthProvider p = new CustomOAuthProvider();
        updateFromMap(p, m);
        return p;
    }

    private void updateFromMap(CustomOAuthProvider p, Map<String, Object> m) {
        if (m.containsKey("name")) p.setName((String) m.get("name"));
        if (m.containsKey("slug")) p.setSlug((String) m.get("slug"));
        if (m.containsKey("icon")) p.setIcon((String) m.get("icon"));
        if (m.containsKey("enabled")) p.setEnabled((Boolean) m.get("enabled"));
        if (m.containsKey("clientId")) p.setClientId((String) m.get("clientId"));
        if (m.containsKey("clientSecret") && !((String) m.get("clientSecret")).isBlank())
            p.setClientSecret((String) m.get("clientSecret"));
        if (m.containsKey("authorizationEndpoint")) p.setAuthorizationEndpoint((String) m.get("authorizationEndpoint"));
        if (m.containsKey("tokenEndpoint")) p.setTokenEndpoint((String) m.get("tokenEndpoint"));
        if (m.containsKey("userInfoEndpoint")) p.setUserInfoEndpoint((String) m.get("userInfoEndpoint"));
        if (m.containsKey("scopes")) p.setScopes((String) m.get("scopes"));
        if (m.containsKey("userIdField")) p.setUserIdField((String) m.get("userIdField"));
        if (m.containsKey("usernameField")) p.setUsernameField((String) m.get("usernameField"));
        if (m.containsKey("displayNameField")) p.setDisplayNameField((String) m.get("displayNameField"));
        if (m.containsKey("emailField")) p.setEmailField((String) m.get("emailField"));
        if (m.containsKey("wellKnown")) p.setWellKnown((String) m.get("wellKnown"));
        if (m.containsKey("authStyle")) p.setAuthStyle((Integer) m.get("authStyle"));
        if (m.containsKey("accessPolicy")) p.setAccessPolicy((String) m.get("accessPolicy"));
        if (m.containsKey("accessDeniedMessage")) p.setAccessDeniedMessage((String) m.get("accessDeniedMessage"));
        p.setUpdatedAt(System.currentTimeMillis());
    }
}
