package com.unifan.FullStackTDE.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "user_streak_freezes",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "freeze_date"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserStreakFreeze {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "freeze_date", nullable = false)
    private LocalDate freezeDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
