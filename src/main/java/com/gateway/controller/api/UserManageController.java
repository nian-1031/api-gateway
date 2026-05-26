package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.User;
import com.gateway.repository.UserRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserManageController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserManageController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // --- Admin: list/search users ---

    @GetMapping("/")
    public ApiResponse<Page<User>> list(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size,
                                         HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        Page<User> users = userRepository.findAll(pageable);
        users.forEach(u -> u.setPassword(null));
        return ApiResponse.ok(users);
    }

    @GetMapping("/search")
    public ApiResponse<Page<User>> search(@RequestParam String keyword,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        Page<User> users = userRepository.findByUsernameContainingOrEmailContaining(keyword, keyword, pageable);
        users.forEach(u -> u.setPassword(null));
        return ApiResponse.ok(users);
    }

    // --- Admin: CRUD user ---

    @PostMapping("/")
    public ApiResponse<User> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        String username = (String) body.get("username");
        String password = (String) body.get("password");
        if (username == null || password == null) return ApiResponse.fail("username and password required");

        if (userRepository.existsByUsername(username)) return ApiResponse.fail("Username already exists");

        User user = User.builder()
            .username(username)
            .password(passwordEncoder.encode(password))
            .role(body.get("role") instanceof Number n ? n.intValue() : 2)
            .status(1)
            .quota(body.get("quota") instanceof Number n ? n.longValue() : 0L)
            .group(body.getOrDefault("group", "default").toString())
            .createdAt(System.currentTimeMillis())
            .build();
        user = userRepository.save(user);
        user.setPassword(null);
        return ApiResponse.ok(user);
    }

    @PutMapping("/")
    public ApiResponse<User> updateUser(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        Long id = body.get("id") instanceof Number n ? n.longValue() : null;
        if (id == null) return ApiResponse.fail("id required");

        return userRepository.findById(id).map(u -> {
            if (body.containsKey("username")) u.setUsername((String) body.get("username"));
            if (body.containsKey("password") && body.get("password") != null) {
                u.setPassword(passwordEncoder.encode((String) body.get("password")));
            }
            if (body.containsKey("role")) {
                int newRole = ((Number) body.get("role")).intValue();
                if (admin.getRole() == 0 || (admin.getRole() == 1 && newRole >= 1)) {
                    u.setRole(newRole);
                }
            }
            if (body.containsKey("status")) u.setStatus(((Number) body.get("status")).intValue());
            if (body.containsKey("quota")) u.setQuota(((Number) body.get("quota")).longValue());
            if (body.containsKey("group")) u.setGroup((String) body.get("group"));
            if (body.containsKey("remark")) u.setRemark((String) body.get("remark"));
            u = userRepository.save(u);
            u.setPassword(null);
            return ApiResponse.ok(u);
        }).orElse(ApiResponse.fail("User not found"));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id, HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        return userRepository.findById(id).map(u -> {
            if (u.getRole() == 0) return ApiResponse.<Void>fail("Cannot delete root user");
            userRepository.delete(u);
            return ApiResponse.<Void>ok(null);
        }).orElse(ApiResponse.fail("User not found"));
    }
}
