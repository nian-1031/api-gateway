package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "model_metadata")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModelMeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 200)
    private String displayName;

    @Column(length = 500)
    private String icon;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String type = "text";

    @Builder.Default
    private Double promptPrice = 1.0;

    @Builder.Default
    private Double completionPrice = 1.0;

    @Builder.Default
    private Integer enabled = 1;

    @Builder.Default
    private Integer sortOrder = 0;

    @Builder.Default
    private Long createdAt = System.currentTimeMillis();
}
