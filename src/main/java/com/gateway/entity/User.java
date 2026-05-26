package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(length = 100)
    private String displayName;

    @Column(length = 100, unique = true)
    private String email;

    @Column(nullable = false)
    @Builder.Default
    private Integer role = 2; // 0=root, 1=admin, 2=user

    @Column(nullable = false)
    @Builder.Default
    private Integer status = 1; // 0=disabled, 1=enabled

    @Builder.Default
    private Long quota = 0L;

    @Builder.Default
    private Long usedQuota = 0L;

    @Builder.Default
    private Long requestCount = 0L;

    @Column(name = "user_group", length = 64)
    @Builder.Default
    private String group = "default";

    @Column(length = 32, unique = true)
    private String accessToken;

    @Column(length = 64)
    private String githubId;

    @Column(length = 128)
    private String wechatId;

    @Column(length = 32, unique = true)
    private String affCode;

    @Column(length = 64)
    private String totpSecret;

    @Builder.Default
    private Boolean totpEnabled = false;

    @Builder.Default
    private Integer affCount = 0;

    @Builder.Default
    private Integer affQuota = 0;

    private Long inviterId;

    @Column(columnDefinition = "TEXT")
    private String setting;

    @Column(length = 255)
    private String remark;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();

    @Builder.Default
    private Long lastLoginAt = 0L;

    @Column(nullable = true)
    private LocalDateTime deletedAt;
}
