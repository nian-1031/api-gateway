package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "channels")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Channel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer type; // 1=OpenAI, 14=Claude, 24=Gemini, 43=DeepSeek, etc.

    @Column(name = "channel_key", columnDefinition = "TEXT", nullable = false)
    private String key;

    @Column(length = 100)
    private String name;

    @Column(nullable = false)
    @Builder.Default
    private Integer status = 1; // 1=enabled, 2=disabled

    @Builder.Default
    private Integer weight = 0;

    @Column(length = 255)
    private String baseUrl;

    @Column(columnDefinition = "TEXT")
    private String models;

    @Column(columnDefinition = "TEXT")
    private String modelMapping;

    @Column(name = "channel_group", length = 64)
    @Builder.Default
    private String group = "default";

    @Builder.Default
    private Long priority = 0L;

    @Builder.Default
    private Integer autoBan = 1;

    @Column(precision = 10, scale = 4)
    private BigDecimal balance;

    private Long balanceUpdatedAt;

    @Builder.Default
    private Long usedQuota = 0L;

    @Builder.Default
    private Integer responseTime = 0;

    private Long testedAt;

    @Column(length = 100)
    private String testModel;

    @Column(length = 64)
    private String tag;

    @Column(columnDefinition = "TEXT")
    private String setting;

    @Column(columnDefinition = "TEXT")
    private String headerOverride;

    @Column(length = 1024)
    private String statusCodeMapping;

    @Column(name = "other_info", columnDefinition = "TEXT")
    private String otherInfo;

    @Column(length = 255)
    private String remark;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();
}
