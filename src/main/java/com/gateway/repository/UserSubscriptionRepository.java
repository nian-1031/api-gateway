package com.gateway.repository;

import com.gateway.entity.UserSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserSubscriptionRepository extends JpaRepository<UserSubscription, Long> {
    List<UserSubscription> findByUserIdOrderByStartAtDesc(Long userId);
    Optional<UserSubscription> findTopByUserIdAndStatusOrderByStartAtDesc(Long userId, String status);
    List<UserSubscription> findByStatus(String status);
}
