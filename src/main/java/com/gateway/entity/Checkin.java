package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "checkins")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Checkin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long checkinAt;

    @Builder.Default
    private Integer quota = 0;
}
