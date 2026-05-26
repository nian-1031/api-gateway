package com.gateway.service;

import com.gateway.entity.SubscriptionPlan;
import com.gateway.entity.User;
import com.gateway.entity.UserSubscription;
import com.gateway.repository.SubscriptionPlanRepository;
import com.gateway.repository.UserRepository;
import com.gateway.repository.UserSubscriptionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class QuotaResetScheduler {

    private final UserSubscriptionRepository subRepo;
    private final SubscriptionPlanRepository planRepo;
    private final UserRepository userRepo;

    public QuotaResetScheduler(UserSubscriptionRepository subRepo,
                               SubscriptionPlanRepository planRepo,
                               UserRepository userRepo) {
        this.subRepo = subRepo;
        this.planRepo = planRepo;
        this.userRepo = userRepo;
    }

    @Scheduled(fixedRate = 3600_000) // every hour
    @Transactional
    public void resetQuotas() {
        long now = System.currentTimeMillis();
        List<UserSubscription> activeSubs = subRepo.findByStatus("active");

        for (UserSubscription sub : activeSubs) {
            SubscriptionPlan plan = planRepo.findById(sub.getPlanId()).orElse(null);
            if (plan == null || plan.getStatus() != 1) continue;

            // Check if expired
            if (sub.getExpiredAt() > 0 && now >= sub.getExpiredAt()) {
                sub.setStatus("expired");
                subRepo.save(sub);
                continue;
            }

            // Reset quota based on resetPeriod
            if (shouldReset(plan.getResetPeriod(), sub.getStartAt(), now)) {
                User user = userRepo.findById(sub.getUserId()).orElse(null);
                if (user != null) {
                    user.setQuota(user.getQuota() + plan.getQuota());
                    userRepo.save(user);
                }
                subRepo.save(sub); // mark last reset
            }
        }
    }

    private boolean shouldReset(String period, long startAt, long now) {
        long elapsed = now - startAt;
        return switch (period) {
            case "daily" -> elapsed > TimeUnit.DAYS.toMillis(1);
            case "weekly" -> elapsed > TimeUnit.DAYS.toMillis(7);
            case "monthly" -> elapsed > TimeUnit.DAYS.toMillis(30);
            default -> false; // "never"
        };
    }
}
