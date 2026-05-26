package com.gateway.controller.api;

import com.gateway.entity.User;
import com.gateway.entity.UserOAuthBinding;
import com.gateway.oauth.*;
import com.gateway.repository.UserOAuthBindingRepository;
import com.gateway.repository.UserRepository;
import com.gateway.security.SessionAuthFilter;
import com.gateway.dto.response.ApiResponse;
import com.gateway.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/api/oauth")
public class OAuthController {

    private final GitHubOAuthProvider gitHubProvider;
    private final OAuthProviderRegistry registry;
    private final UserRepository userRepository;
    private final UserOAuthBindingRepository bindingRepository;
    private final UserService userService;

    @Value("${gateway.oauth.github.redirect-uri:http://localhost:5173/oauth/callback/github}")
    private String githubRedirectUri;

    @Value("${gateway.oauth.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public OAuthController(GitHubOAuthProvider gitHubProvider, OAuthProviderRegistry registry,
                           UserRepository userRepository, UserOAuthBindingRepository bindingRepository,
                           UserService userService) {
        this.gitHubProvider = gitHubProvider;
        this.registry = registry;
        this.userRepository = userRepository;
        this.bindingRepository = bindingRepository;
        this.userService = userService;
    }

    private OAuthProvider getProvider(String name) {
        if ("github".equals(name)) return gitHubProvider;
        return registry.getProvider(name);
    }

    @GetMapping("/{provider}")
    public ApiResponse<Map<String, String>> getAuthUrl(@PathVariable String provider,
                                                        @RequestParam(required = false) String aff,
                                                        HttpServletRequest request) {
        OAuthProvider p = getProvider(provider);
        if (p == null || !p.isEnabled()) {
            return ApiResponse.fail("OAuth provider not available: " + provider);
        }

        String state = generateState();
        HttpSession session = request.getSession(true);
        session.setAttribute("oauth_state", state);
        session.setAttribute("oauth_provider", provider);
        if (aff != null && !aff.isBlank()) {
            session.setAttribute("aff", aff);
        }

        String redirectUri = getRedirectUri(provider);
        String authUrl = p.getAuthorizationUrl(state, redirectUri);

        return ApiResponse.ok(Map.of("state", state, "authUrl", authUrl));
    }

    @PostMapping("/{provider}/callback")
    public ApiResponse<User> handleCallback(@PathVariable String provider,
                                             @RequestBody Map<String, String> body,
                                             HttpServletRequest request) {
        OAuthProvider p = getProvider(provider);
        if (p == null || !p.isEnabled()) {
            return ApiResponse.fail("OAuth provider not available");
        }

        HttpSession session = request.getSession(true);
        String savedState = (String) session.getAttribute("oauth_state");
        String code = body.get("code");
        String state = body.get("state");

        if (savedState == null || !savedState.equals(state)) {
            return ApiResponse.fail("Invalid state parameter");
        }

        try {
            String redirectUri = getRedirectUri(provider);
            OAuthToken token = p.exchangeToken(code, redirectUri);
            OAuthUser oauthUser = p.getUserInfo(token);

            User user = findOrCreateUser(p, oauthUser, session);
            if (user.getStatus() == 0) {
                return ApiResponse.fail("Account is disabled");
            }

            user.setLastLoginAt(System.currentTimeMillis());
            userRepository.save(user);

            session.setAttribute(SessionAuthFilter.SESSION_USER_KEY, user);
            session.removeAttribute("oauth_state");
            session.removeAttribute("oauth_provider");

            user.setPassword(null);
            return ApiResponse.ok(user);
        } catch (Exception e) {
            return ApiResponse.fail("OAuth login failed: " + e.getMessage());
        }
    }

    private User findOrCreateUser(OAuthProvider p, OAuthUser oauthUser, HttpSession session) {
        String providerIdField = p.getProviderIdField();
        User user = null;

        // Built-in providers: lookup by entity field (githubId, wechatId)
        if (providerIdField != null) {
            if ("githubId".equals(providerIdField)) {
                user = userRepository.findByGithubId(oauthUser.getProviderUserId()).orElse(null);
            } else if ("wechatId".equals(providerIdField)) {
                user = userRepository.findByWechatId(oauthUser.getProviderUserId()).orElse(null);
            }
        } else if (p instanceof GenericOAuthProvider gen) {
            // Custom providers: lookup by user_oauth_bindings table
            user = bindingRepository.findByProviderIdAndProviderUserId(gen.getProviderId(), oauthUser.getProviderUserId())
                    .map(binding -> userRepository.findById(binding.getUserId()).orElse(null))
                    .orElse(null);
        }

        if (user != null) return user;

        // Create new user
        String username;
        if (p instanceof GenericOAuthProvider gen) {
            username = gen.getSlug() + "_" + oauthUser.getProviderUserId();
        } else {
            username = (providerIdField != null ? providerIdField.replace("Id", "") : "oauth")
                    + "_" + oauthUser.getProviderUserId();
        }

        if (oauthUser.getUsername() != null && !oauthUser.getUsername().isBlank()
                && !userRepository.existsByUsername(oauthUser.getUsername())) {
            username = oauthUser.getUsername();
        }

        String displayName = oauthUser.getDisplayName() != null ? oauthUser.getDisplayName()
                : (oauthUser.getUsername() != null ? oauthUser.getUsername() : p.getName() + " User");

        user = User.builder()
                .username(username)
                .password("")
                .displayName(displayName)
                .email(oauthUser.getEmail())
                .role(2)
                .status(1)
                .quota(0L)
                .group("default")
                .affCode(generateAffCode())
                .createdAt(System.currentTimeMillis())
                .build();

        if (providerIdField != null) {
            if ("githubId".equals(providerIdField)) {
                user.setGithubId(oauthUser.getProviderUserId());
            } else if ("wechatId".equals(providerIdField)) {
                user.setWechatId(oauthUser.getProviderUserId());
            }
        }

        User saved = userRepository.save(user);

        // For custom providers, create the binding
        if (p instanceof GenericOAuthProvider gen) {
            UserOAuthBinding binding = UserOAuthBinding.builder()
                    .userId(saved.getId())
                    .providerId(gen.getProviderId())
                    .providerUserId(oauthUser.getProviderUserId())
                    .createdAt(System.currentTimeMillis())
                    .build();
            bindingRepository.save(binding);
        }

        // Handle affiliate
        String affCode = (String) session.getAttribute("aff");
        if (affCode != null && !affCode.isBlank()) {
            userRepository.findByAffCode(affCode).ifPresent(inviter -> {
                saved.setInviterId(inviter.getId());
                userRepository.save(saved);
                int reward = 500;
                inviter.setAffCount(inviter.getAffCount() + 1);
                inviter.setAffQuota(inviter.getAffQuota() + reward);
                inviter.setQuota(inviter.getQuota() + reward);
                userRepository.save(inviter);
            });
            session.removeAttribute("aff");
        }

        return saved;
    }

    private String getRedirectUri(String provider) {
        if ("github".equals(provider)) return githubRedirectUri;
        return frontendUrl + "/oauth/callback/" + provider;
    }

    private String generateState() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String generateAffCode() {
        byte[] bytes = new byte[6];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, 8);
    }
}
