package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "top_ups")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TopUp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long amount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal money;

    @Column(nullable = false, unique = true, length = 255)
    private String tradeNo;

    @Column(length = 50)
    private String paymentMethod;

    @Builder.Default
    private Long createAt = System.currentTimeMillis();

    private Long completeAt;

    @Builder.Default
    private String status = "pending";
}
