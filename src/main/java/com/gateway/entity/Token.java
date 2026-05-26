package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tokens")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Token {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(name = "token_key", nullable = false, unique = true, length = 128)
    private String key;

    @Column(length = 100)
    private String name;

    @Column(nullable = false)
    @Builder.Default
    private Integer status = 1; // 1=enabled, 2=exhausted, 3=expired

    @Builder.Default
    private Long accessedAt = 0L;

    @Builder.Default
    private Long expiredAt = -1L; // -1 = never expires

    @Builder.Default
    private Long remainQuota = 0L;

    @Builder.Default
    private Boolean unlimitedQuota = false;

    @Builder.Default
    private Boolean modelLimitsEnabled = false;

    @Column(columnDefinition = "TEXT")
    private String modelLimits;

    @Column(length = 1024)
    private String allowIps;

    @Builder.Default
    private Long usedQuota = 0L;

    @Column(name = "token_group", length = 64)
    @Builder.Default
    private String group = "";

    @Builder.Default
    private Boolean crossGroupRetry = false;

    @Column(nullable = true)
    private LocalDateTime deletedAt;

    // Transient: loaded from User when needed
    @Transient
    private Long userQuota;

    @Transient
    private String userGroup;

    @Transient
    private Integer userStatus;
}
