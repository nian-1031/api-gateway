package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_subscriptions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long planId;

    @Builder.Default
    @Column(length = 20)
    private String status = "active";

    @Builder.Default
    private Long startAt = System.currentTimeMillis();

    @Builder.Default
    private Long expiredAt = 0L;

    @Builder.Default
    private Long quotaUsed = 0L;

    @Column(length = 255)
    private String tradeNo;
}
