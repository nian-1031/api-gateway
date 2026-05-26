package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.Token;
import com.gateway.entity.User;
import com.gateway.security.SessionAuthFilter;
import com.gateway.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/token")
public class TokenController {

    private final TokenService tokenService;

    public TokenController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @GetMapping
    public ApiResponse<List<Token>> list(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");
        return ApiResponse.ok(tokenService.listByUser(user.getId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<Token> get(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        return tokenService.findById(id)
            .filter(t -> t.getUserId().equals(user.getId()))
            .map(t -> {
                t.setKey(maskKey(t.getKey()));
                return ApiResponse.ok(t);
            })
            .orElse(ApiResponse.fail("Token not found"));
    }

    @PostMapping
    public ApiResponse<Token> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        String name = (String) body.getOrDefault("name", "Default");
        Long quota = body.get("remainQuota") instanceof Number n ? n.longValue() : null;
        Long expiredAt = body.get("expiredAt") instanceof Number n ? n.longValue() : null;

        Token token = tokenService.create(user, name, quota, expiredAt);

        // Optional: model limits and IP whitelist
        if (body.containsKey("modelLimitsEnabled")) {
            token.setModelLimitsEnabled((Boolean) body.get("modelLimitsEnabled"));
        }
        if (body.containsKey("modelLimits")) {
            token.setModelLimits((String) body.get("modelLimits"));
        }
        if (body.containsKey("allowIps")) {
            token.setAllowIps((String) body.get("allowIps"));
        }
        if (body.containsKey("modelLimits") || body.containsKey("allowIps")) {
            tokenService.update(token);
        }

        return ApiResponse.ok(token); // Return full key on creation only
    }

    @PutMapping
    public ApiResponse<Token> update(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Long id = body.get("id") instanceof Number n ? n.longValue() : null;
        if (id == null) return ApiResponse.fail("Token id required");

        return tokenService.findById(id)
            .filter(t -> t.getUserId().equals(user.getId()))
            .map(t -> {
                if (body.containsKey("name")) t.setName((String) body.get("name"));
                if (body.containsKey("status")) t.setStatus(((Number) body.get("status")).intValue());
                if (body.containsKey("remainQuota")) t.setRemainQuota(((Number) body.get("remainQuota")).longValue());
                if (body.containsKey("modelLimitsEnabled")) t.setModelLimitsEnabled((Boolean) body.get("modelLimitsEnabled"));
                if (body.containsKey("modelLimits")) t.setModelLimits((String) body.get("modelLimits"));
                if (body.containsKey("allowIps")) t.setAllowIps((String) body.get("allowIps"));
                Token updated = tokenService.update(t);
                updated.setKey(maskKey(updated.getKey()));
                return ApiResponse.ok(updated);
            })
            .orElse(ApiResponse.fail("Token not found"));
    }

    @PostMapping("/{id}/key")
    public ApiResponse<Map<String, String>> revealKey(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        return tokenService.findById(id)
            .filter(t -> t.getUserId().equals(user.getId()))
            .map(t -> ApiResponse.ok(Map.of("key", t.getKey())))
            .orElse(ApiResponse.fail("Token not found"));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");
        tokenService.delete(id, user);
        return ApiResponse.ok(null);
    }

    private String maskKey(String key) {
        if (key == null || key.length() <= 10) return key;
        return key.substring(0, 6) + "****" + key.substring(key.length() - 4);
    }
}
