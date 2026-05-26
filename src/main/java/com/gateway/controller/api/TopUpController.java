package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.TopUp;
import com.gateway.entity.User;
import com.gateway.repository.TopUpRepository;
import com.gateway.repository.UserRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/topup")
public class TopUpController {

    private final TopUpRepository topUpRepository;
    private final UserRepository userRepository;

    public TopUpController(TopUpRepository topUpRepository, UserRepository userRepository) {
        this.topUpRepository = topUpRepository;
        this.userRepository = userRepository;
    }

    // --- Admin: list all ---

    @GetMapping
    public ApiResponse<Page<TopUp>> list(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "20") int size,
                                          HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        return ApiResponse.ok(topUpRepository.findAll(pageable));
    }

    // --- User: list own ---

    @GetMapping("/self")
    public ApiResponse<Page<TopUp>> self(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "20") int size,
                                          HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        return ApiResponse.ok(topUpRepository.findByUserIdOrderByCreateAtDesc(user.getId(), pageable));
    }

    // --- Admin: manually add quota to a user ---

    @PostMapping
    @Transactional
    public ApiResponse<TopUp> addQuota(@RequestBody Map<String, Object> body,
                                        HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        Long userId = body.get("userId") instanceof Number n ? n.longValue() : null;
        Long amount = body.get("amount") instanceof Number n ? n.longValue() : null;
        if (userId == null || amount == null || amount <= 0) {
            return ApiResponse.fail("userId and amount required");
        }

        User target = userRepository.findById(userId).orElse(null);
        if (target == null) return ApiResponse.fail("User not found");

        TopUp topUp = TopUp.builder()
            .userId(userId)
            .amount(amount)
            .money(BigDecimal.ZERO)
            .tradeNo("manual-" + UUID.randomUUID().toString().substring(0, 8))
            .paymentMethod("manual")
            .status("completed")
            .createAt(System.currentTimeMillis())
            .completeAt(System.currentTimeMillis())
            .build();
        topUp = topUpRepository.save(topUp);

        target.setQuota(target.getQuota() + amount);
        userRepository.save(target);

        return ApiResponse.ok(topUp);
    }

    // --- User: create checkout order ---

    @PostMapping("/checkout")
    public ApiResponse<TopUp> checkout(@RequestBody Map<String, Object> body,
                                        HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Long amount = body.get("amount") instanceof Number n ? n.longValue() : null;
        String method = body.get("paymentMethod") instanceof String s ? s : "alipay";
        if (amount == null || amount <= 0) return ApiResponse.fail("amount required");

        // Simple pricing: 1000 tokens = ¥1
        BigDecimal money = BigDecimal.valueOf(amount).divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP);

        TopUp topUp = TopUp.builder()
            .userId(user.getId())
            .amount(amount)
            .money(money)
            .tradeNo("pay-" + UUID.randomUUID().toString().substring(0, 12))
            .paymentMethod(method)
            .status("pending")
            .createAt(System.currentTimeMillis())
            .build();
        topUp = topUpRepository.save(topUp);
        return ApiResponse.ok("Order created, proceed to payment", topUp);
    }

    // --- User: pay for an order (mock) ---

    @PostMapping("/pay/{id}")
    @Transactional
    public ApiResponse<TopUp> pay(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        TopUp topUp = topUpRepository.findById(id).orElse(null);
        if (topUp == null || !topUp.getUserId().equals(user.getId())) {
            return ApiResponse.fail("Order not found");
        }
        if (!"pending".equals(topUp.getStatus())) {
            return ApiResponse.fail("Order is not pending");
        }

        // Mock payment success
        topUp.setStatus("completed");
        topUp.setCompleteAt(System.currentTimeMillis());
        topUpRepository.save(topUp);

        user.setQuota(user.getQuota() + topUp.getAmount());
        userRepository.save(user);

        return ApiResponse.ok("Payment successful", topUp);
    }

    // --- User: cancel order ---

    @DeleteMapping("/pay/{id}")
    public ApiResponse<?> cancelPay(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        TopUp topUp = topUpRepository.findById(id).orElse(null);
        if (topUp == null || !topUp.getUserId().equals(user.getId())) {
            return ApiResponse.fail("Order not found");
        }
        if (!"pending".equals(topUp.getStatus())) {
            return ApiResponse.fail("Cannot cancel completed order");
        }
        topUp.setStatus("failed");
        topUpRepository.save(topUp);
        return ApiResponse.ok("Cancelled");
    }

    // --- Public: pricing info ---

    @GetMapping("/pricing")
    public ApiResponse<Map<String, Object>> pricing() {
        return ApiResponse.ok(Map.of(
            "rate", Map.of("tokens", 1000, "price", "¥1.00"),
            "presets", new long[]{10000, 50000, 100000, 500000, 1000000}
        ));
    }
}
