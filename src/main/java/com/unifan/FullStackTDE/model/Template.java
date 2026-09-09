package com.unifan.FullStackTDE.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "template")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Template {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;
}
