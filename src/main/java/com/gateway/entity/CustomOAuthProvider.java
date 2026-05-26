package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "custom_oauth_providers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomOAuthProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String icon;

    @Builder.Default
    private Boolean enabled = false;

    @Column(nullable = false, length = 255)
    private String clientId;

    @Column(nullable = false, length = 255)
    private String clientSecret;

    @Column(nullable = false, length = 512)
    private String authorizationEndpoint;

    @Column(nullable = false, length = 512)
    private String tokenEndpoint;

    @Column(nullable = false, length = 512)
    private String userInfoEndpoint;

    @Column(length = 255)
    private String scopes;

    @Column(length = 64)
    @Builder.Default
    private String userIdField = "id";

    @Column(length = 64)
    @Builder.Default
    private String usernameField = "username";

    @Column(length = 64)
    @Builder.Default
    private String displayNameField = "name";

    @Column(length = 64)
    @Builder.Default
    private String emailField = "email";

    @Column(length = 512)
    private String wellKnown;

    @Builder.Default
    private Integer authStyle = 1; // 0=auto, 1=params, 2=header

    @Column(columnDefinition = "TEXT")
    private String accessPolicy;

    @Column(columnDefinition = "TEXT")
    private String accessDeniedMessage;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();

    @Builder.Default
    private Long updatedAt = System.currentTimeMillis();
}
