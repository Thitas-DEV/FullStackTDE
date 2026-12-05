package com.unifan.FullStackTDE.model;

import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.GoalPeriod;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "user_goals",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "period", "action_type", "goal_date"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 32)
    private GoalActionType actionType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GoalPeriod period;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "target_count", nullable = false)
    private Integer targetCount;

    @Column(name = "current_count", nullable = false)
    @Builder.Default
    private Integer currentCount = 0;

    @Column(name = "goal_date", nullable = false)
    private LocalDate goalDate;

    @Column(nullable = false)
    @Builder.Default
    private boolean completed = false;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
