package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_oauth_bindings", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"userId", "providerId"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserOAuthBinding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long providerId;

    @Column(nullable = false, length = 255)
    private String providerUserId;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();
}
