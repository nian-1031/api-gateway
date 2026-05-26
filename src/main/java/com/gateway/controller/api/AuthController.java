package com.gateway.controller.api;

import com.gateway.controller.api.CaptchaController;
import com.gateway.dto.request.LoginRequest;
import com.gateway.dto.request.RegisterRequest;
import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.User;
import com.gateway.security.SessionAuthFilter;
import com.gateway.service.TotpService;
import com.gateway.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class AuthController {

    private final UserService userService;
    private final TotpService totpService;

    public AuthController(UserService userService, TotpService totpService) {
        this.userService = userService;
        this.totpService = totpService;
    }

    @PostMapping("/register")
    public ApiResponse<User> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest request) {
        try {
            if (!CaptchaController.verify(request, req.getCaptcha())) {
                return ApiResponse.fail("验证码错误");
            }
            User user = userService.register(req);
            user.setPassword(null);
            return ApiResponse.ok("Registration successful", user);
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ApiResponse<?> login(@Valid @RequestBody LoginRequest req, HttpServletRequest httpReq) {
        try {
            if (!CaptchaController.verify(httpReq, req.getCaptcha())) {
                return ApiResponse.fail("验证码错误");
            }
            User user = userService.authenticate(req);
            if (Boolean.TRUE.equals(user.getTotpEnabled())) {
                // 2FA enabled — store user in temp session, require TOTP
                HttpSession session = httpReq.getSession(true);
                session.setAttribute("totp_pending_user_id", user.getId());
                user.setPassword(null);
                user.setTotpSecret(null);
                return ApiResponse.ok(Map.of("totpRequired", true, "user", user));
            }
            // No 2FA — complete login
            user.setLastLoginAt(System.currentTimeMillis());
            userService.update(user);
            HttpSession session = httpReq.getSession(true);
            session.setAttribute(SessionAuthFilter.SESSION_USER_KEY, user);
            user.setPassword(null);
            user.setTotpSecret(null);
            return ApiResponse.ok(user);
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/login/totp")
    public ApiResponse<?> verifyTotp(@RequestBody Map<String, String> body, HttpServletRequest httpReq) {
        String code = body.get("code");
        if (code == null || code.isBlank()) {
            return ApiResponse.fail("请输入验证码");
        }

        HttpSession session = httpReq.getSession(true);
        Long userId = (Long) session.getAttribute("totp_pending_user_id");
        if (userId == null) {
            return ApiResponse.fail("请先登录");
        }

        User user = userService.findById(userId).orElse(null);
        if (user == null) {
            return ApiResponse.fail("用户不存在");
        }

        if (!totpService.verifyCode(user.getTotpSecret(), code)) {
            return ApiResponse.fail("验证码错误");
        }

        // Complete login
        user.setLastLoginAt(System.currentTimeMillis());
        userService.update(user);

        session.removeAttribute("totp_pending_user_id");
        session.setAttribute(SessionAuthFilter.SESSION_USER_KEY, user);

        user.setPassword(null);
        user.setTotpSecret(null);
        return ApiResponse.ok(user);
    }

    @GetMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest httpReq) {
        userService.logout(httpReq);
        return ApiResponse.ok(null);
    }

    @GetMapping("/self")
    public ApiResponse<User> getSelf(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) {
            return ApiResponse.fail("Not logged in");
        }
        user.setPassword(null);
        user.setTotpSecret(null);
        return ApiResponse.ok(user);
    }

    @PutMapping("/self")
    public ApiResponse<User> updateSelf(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) {
            return ApiResponse.fail("Not logged in");
        }
        if (body.containsKey("displayName")) {
            user.setDisplayName(body.get("displayName"));
        }
        if (body.containsKey("email")) {
            user.setEmail(body.get("email"));
        }
        user = userService.update(user);
        user.setPassword(null);
        user.setTotpSecret(null);
        return ApiResponse.ok(user);
    }

    @GetMapping("/check-username")
    public ApiResponse<Map<String, Boolean>> checkUsername(@RequestParam String username) {
        return ApiResponse.ok(Map.of("taken", userService.isUsernameTaken(username)));
    }

    @GetMapping("/invite")
    public ApiResponse<?> inviteInfo(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        return ApiResponse.ok(Map.of(
            "affCode", user.getAffCode() != null ? user.getAffCode() : "",
            "affCount", user.getAffCount(),
            "affQuota", user.getAffQuota(),
            "inviteUrl", "/register?aff=" + (user.getAffCode() != null ? user.getAffCode() : "")
        ));
    }

    // === TOTP / 2FA ===

    @PostMapping("/totp/setup")
    public ApiResponse<?> setupTotp(HttpServletRequest request) {
        User sessionUser = SessionAuthFilter.getCurrentUser(request);
        if (sessionUser == null) return ApiResponse.fail("Not logged in");

        User user = userService.findById(sessionUser.getId()).orElse(null);
        if (user == null) return ApiResponse.fail("User not found");

        if (Boolean.TRUE.equals(user.getTotpEnabled())) {
            return ApiResponse.fail("2FA is already enabled");
        }

        String secret = totpService.generateSecret();
        String qrUrl = totpService.generateQrCodeUrl(secret, user.getUsername(), "AI Gateway");

        user.setTotpSecret(secret);
        userService.update(user);

        return ApiResponse.ok(Map.of("secret", secret, "qrUrl", qrUrl));
    }

    @PostMapping("/totp/enable")
    public ApiResponse<?> enableTotp(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User sessionUser = SessionAuthFilter.getCurrentUser(request);
        if (sessionUser == null) return ApiResponse.fail("Not logged in");

        User user = userService.findById(sessionUser.getId()).orElse(null);
        if (user == null) return ApiResponse.fail("User not found");

        String code = body.get("code");
        if (code == null || code.isBlank()) {
            return ApiResponse.fail("请输入验证码");
        }

        if (user.getTotpSecret() == null || user.getTotpSecret().isBlank()) {
            return ApiResponse.fail("请先生成 2FA 密钥");
        }

        if (!totpService.verifyCode(user.getTotpSecret(), code)) {
            return ApiResponse.fail("验证码错误，请检查时间同步");
        }

        user.setTotpEnabled(true);
        userService.update(user);

        return ApiResponse.ok(Map.of("enabled", true));
    }

    @PostMapping("/totp/disable")
    public ApiResponse<?> disableTotp(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User sessionUser = SessionAuthFilter.getCurrentUser(request);
        if (sessionUser == null) return ApiResponse.fail("Not logged in");

        User user = userService.findById(sessionUser.getId()).orElse(null);
        if (user == null) return ApiResponse.fail("User not found");

        String code = body.get("code");
        if (code == null || code.isBlank()) {
            return ApiResponse.fail("请输入验证码");
        }

        if (!totpService.verifyCode(user.getTotpSecret(), code)) {
            return ApiResponse.fail("验证码错误");
        }

        user.setTotpEnabled(false);
        user.setTotpSecret(null);
        userService.update(user);

        return ApiResponse.ok(Map.of("enabled", false));
    }

    @GetMapping("/totp/status")
    public ApiResponse<Map<String, Boolean>> totpStatus(HttpServletRequest request) {
        User sessionUser = SessionAuthFilter.getCurrentUser(request);
        if (sessionUser == null) return ApiResponse.fail("Not logged in");

        User user = userService.findById(sessionUser.getId()).orElse(null);
        if (user == null) return ApiResponse.fail("User not found");

        return ApiResponse.ok(Map.of("enabled", Boolean.TRUE.equals(user.getTotpEnabled())));
    }
}
