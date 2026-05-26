package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.Redemption;
import com.gateway.entity.User;
import com.gateway.repository.RedemptionRepository;
import com.gateway.repository.UserRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/redemption")
public class RedemptionController {

    private final RedemptionRepository redemptionRepository;
    private final UserRepository userRepository;
    private final java.security.SecureRandom random = new java.security.SecureRandom();

    public RedemptionController(RedemptionRepository redemptionRepository,
                                UserRepository userRepository) {
        this.redemptionRepository = redemptionRepository;
        this.userRepository = userRepository;
    }

    // --- Admin: list ---

    @GetMapping
    public ApiResponse<Page<Redemption>> list(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        return ApiResponse.ok(redemptionRepository.findAll(pageable));
    }

    // --- Admin: batch generate ---

    @PostMapping("/generate")
    public ApiResponse<List<Redemption>> generate(@RequestBody Map<String, Object> body,
                                                   HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        int count = body.get("count") instanceof Number n ? Math.min(n.intValue(), 1000) : 10;
        int quota = body.get("quota") instanceof Number n ? n.intValue() : 100;
        String name = body.getOrDefault("name", "兑换码").toString();

        List<Redemption> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String key = generateCode();
            Redemption r = Redemption.builder()
                .key(key)
                .name(name)
                .quota(quota)
                .userId(admin.getId())
                .status(1)
                .createdAt(System.currentTimeMillis())
                .build();
            list.add(redemptionRepository.save(r));
        }
        return ApiResponse.ok(list);
    }

    // --- Admin: delete ---

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        redemptionRepository.deleteById(id);
        return ApiResponse.ok(null);
    }

    // --- User: redeem ---

    @PostMapping("/redeem")
    @Transactional
    public ApiResponse<Map<String, Object>> redeem(@RequestBody Map<String, String> body,
                                                    HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        String code = body.get("key");
        if (code == null || code.isBlank()) return ApiResponse.fail("Code required");

        Redemption r = redemptionRepository.findByKey(code).orElse(null);
        if (r == null) return ApiResponse.fail("Invalid redemption code");
        if (r.getStatus() != 1) return ApiResponse.fail("Code already used or expired");
        if (r.getExpiredAt() > 0 && r.getExpiredAt() < System.currentTimeMillis()) {
            return ApiResponse.fail("Code expired");
        }

        r.setStatus(2);
        r.setRedeemedAt(System.currentTimeMillis());
        r.setUsedUserId(user.getId());
        redemptionRepository.save(r);

        user.setQuota(user.getQuota() + r.getQuota());
        userRepository.save(user);

        return ApiResponse.ok(Map.of("quota", r.getQuota(), "message", "兑换成功，获得 " + r.getQuota() + " 额度"));
    }

    private String generateCode() {
        byte[] bytes = new byte[12];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
