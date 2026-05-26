package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "redemptions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Redemption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(name = "redeem_key", nullable = false, unique = true, length = 32)
    private String key;

    @Column(nullable = false)
    @Builder.Default
    private Integer status = 1; // 1=active, 2=used, 3=expired

    @Column(length = 100)
    private String name;

    @Builder.Default
    private Integer quota = 100;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();

    private Long redeemedAt;

    private Long usedUserId;

    @Builder.Default
    private Long expiredAt = 0L;

    @Column(nullable = true)
    private LocalDateTime deletedAt;
}
