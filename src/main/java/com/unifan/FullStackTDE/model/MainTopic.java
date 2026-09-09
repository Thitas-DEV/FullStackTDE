package com.unifan.FullStackTDE.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "main_topic")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MainTopic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 150)
    private String name;
}
