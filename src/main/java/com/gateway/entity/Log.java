package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Log {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();

    @Builder.Default
    private Integer type = 0; // 0=unknown, 1=topup, 2=consume, 3=manage, 4=system, 5=error, 6=refund

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(length = 50)
    private String username;

    @Column(length = 100)
    private String tokenName;

    @Column(length = 100)
    private String modelName;

    @Builder.Default
    private Integer quota = 0;

    @Builder.Default
    private Integer promptTokens = 0;

    @Builder.Default
    private Integer completionTokens = 0;

    @Builder.Default
    private Integer useTime = 0;

    @Builder.Default
    private Boolean isStream = false;

    private Long channelId;

    @Column(length = 100)
    private String channelName;

    private Long tokenId;

    @Column(name = "log_group", length = 64)
    private String group;

    @Column(length = 45)
    private String ip;

    @Column(length = 64)
    private String requestId;

    @Column(columnDefinition = "TEXT")
    private String other;
}
