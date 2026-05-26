package com.gateway.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "options")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Option {

    @Id
    @Column(name = "option_key", length = 128)
    private String key;

    @Column(name = "option_value", columnDefinition = "TEXT")
    private String value;
}
