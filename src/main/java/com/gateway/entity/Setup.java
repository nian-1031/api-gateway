package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "setup")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Setup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String version;

    @Builder.Default
    private Long initializedAt = System.currentTimeMillis();
}
