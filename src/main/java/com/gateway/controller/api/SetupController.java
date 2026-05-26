package com.gateway.controller.api;

import com.gateway.dto.request.RegisterRequest;
import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.User;
import com.gateway.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SetupController {

    private final UserService userService;

    public SetupController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/setup")
    public ApiResponse<Map<String, Boolean>> checkSetup() {
        return ApiResponse.ok(Map.of("setup", userService.isSetup()));
    }

    @PostMapping("/setup")
    public ApiResponse<User> setup(@Valid @RequestBody RegisterRequest req) {
        if (userService.isSetup()) {
            return ApiResponse.fail("System already initialized");
        }
        User user = userService.setupRoot(req.getUsername(), req.getPassword());
        user.setPassword(null);
        return ApiResponse.ok("Root account created", user);
    }

    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        boolean setup = userService.isSetup();
        return ApiResponse.ok(Map.of(
            "initialized", setup,
            "version", "0.1.0"
        ));
    }
}
