package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.service.CaptchaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
public class CaptchaController {

    private static final String SESSION_KEY = "captcha_code";

    private final CaptchaService captchaService;

    public CaptchaController(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @GetMapping("/api/captcha")
    public ApiResponse<Map<String, String>> getCaptcha(HttpServletRequest request) throws IOException {
        String code = captchaService.generateCode();
        String image = captchaService.generateBase64Image(code);

        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_KEY, code);

        return ApiResponse.ok(Map.of("image", image));
    }

    public static boolean verify(HttpServletRequest request, String code) {
        if (code == null || code.isBlank()) return false;
        HttpSession session = request.getSession(false);
        if (session == null) return false;
        String stored = (String) session.getAttribute(SESSION_KEY);
        if (stored == null) return false;
        session.removeAttribute(SESSION_KEY); // one-time use
        return stored.equalsIgnoreCase(code);
    }
}
