package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.SubscriptionPlan;
import com.gateway.entity.User;
import com.gateway.entity.UserSubscription;
import com.gateway.repository.SubscriptionPlanRepository;
import com.gateway.repository.UserRepository;
import com.gateway.repository.UserSubscriptionRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subscription")
public class SubscriptionController {

    private final SubscriptionPlanRepository planRepo;
    private final UserSubscriptionRepository subRepo;
    private final UserRepository userRepo;

    public SubscriptionController(SubscriptionPlanRepository planRepo,
                                  UserSubscriptionRepository subRepo,
                                  UserRepository userRepo) {
        this.planRepo = planRepo;
        this.subRepo = subRepo;
        this.userRepo = userRepo;
    }

    // --- Public: list active plans ---

    @GetMapping("/plans")
    public ApiResponse<List<SubscriptionPlan>> plans() {
        return ApiResponse.ok(planRepo.findByStatusOrderByPriceAsc(1));
    }

    // --- User: my subscription ---

    @GetMapping("/my")
    public ApiResponse<?> mySubscription(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        UserSubscription sub = subRepo.findTopByUserIdAndStatusOrderByStartAtDesc(user.getId(), "active").orElse(null);
        SubscriptionPlan plan = sub != null ? planRepo.findById(sub.getPlanId()).orElse(null) : null;
        Map<String, Object> result = new HashMap<>();
        result.put("subscription", sub);
        result.put("plan", plan);
        return ApiResponse.ok(result);
    }

    // --- User: subscribe to a plan ---

    @PostMapping("/subscribe")
    @Transactional
    public ApiResponse<?> subscribe(@RequestBody Map<String, Object> body,
                                    HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Long planId = body.get("planId") instanceof Number n ? n.longValue() : null;
        if (planId == null) return ApiResponse.fail("planId required");

        SubscriptionPlan plan = planRepo.findById(planId).orElse(null);
        if (plan == null || plan.getStatus() != 1) return ApiResponse.fail("Plan not available");

        // Cancel existing active subscription
        UserSubscription existing = subRepo.findTopByUserIdAndStatusOrderByStartAtDesc(user.getId(), "active").orElse(null);
        if (existing != null) {
            existing.setStatus("cancelled");
            subRepo.save(existing);
        }

        long now = System.currentTimeMillis();
        long expireTime = now;
        switch (plan.getDuration()) {
            case "year": expireTime = now + 365L * 24 * 3600 * 1000; break;
            case "month": expireTime = now + 30L * 24 * 3600 * 1000; break;
            case "day": expireTime = now + 24L * 3600 * 1000; break;
        }

        UserSubscription sub = UserSubscription.builder()
            .userId(user.getId())
            .planId(planId)
            .status("active")
            .startAt(now)
            .expiredAt(expireTime)
            .build();
        subRepo.save(sub);

        // For now, simulate payment — in production, payment would happen first
        user.setQuota(user.getQuota() + plan.getQuota());
        userRepo.save(user);

        return ApiResponse.ok("Subscribed successfully", Map.of("subscription", sub, "plan", plan));
    }

    // --- Admin: CRUD plans ---

    @GetMapping("/admin/plans")
    public ApiResponse<List<SubscriptionPlan>> adminPlans(HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");
        return ApiResponse.ok(planRepo.findAll());
    }

    @PostMapping("/admin/plans")
    public ApiResponse<SubscriptionPlan> createPlan(@RequestBody SubscriptionPlan plan,
                                                     HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");
        plan.setCreatedAt(System.currentTimeMillis());
        plan.setUpdatedAt(System.currentTimeMillis());
        return ApiResponse.ok(planRepo.save(plan));
    }

    @PutMapping("/admin/plans/{id}")
    public ApiResponse<SubscriptionPlan> updatePlan(@PathVariable Long id,
                                                     @RequestBody SubscriptionPlan update,
                                                     HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        SubscriptionPlan plan = planRepo.findById(id).orElse(null);
        if (plan == null) return ApiResponse.fail("Plan not found");

        if (update.getName() != null) plan.setName(update.getName());
        if (update.getDescription() != null) plan.setDescription(update.getDescription());
        if (update.getPrice() != null) plan.setPrice(update.getPrice());
        if (update.getQuota() != null) plan.setQuota(update.getQuota());
        if (update.getDuration() != null) plan.setDuration(update.getDuration());
        if (update.getResetPeriod() != null) plan.setResetPeriod(update.getResetPeriod());
        if (update.getStatus() != null) plan.setStatus(update.getStatus());
        plan.setUpdatedAt(System.currentTimeMillis());

        return ApiResponse.ok(planRepo.save(plan));
    }

    @DeleteMapping("/admin/plans/{id}")
    public ApiResponse<?> deletePlan(@PathVariable Long id, HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");
        planRepo.deleteById(id);
        return ApiResponse.ok("Deleted");
    }
}
