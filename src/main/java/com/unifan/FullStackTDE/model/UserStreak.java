package com.unifan.FullStackTDE.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "user_streaks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserStreak {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "current_streak", nullable = false)
    @Builder.Default
    private int currentStreak = 0;

    @Column(name = "longest_streak", nullable = false)
    @Builder.Default
    private int longestStreak = 0;

    @Column(name = "last_completed_date")
    private LocalDate lastCompletedDate;

    @Column(name = "current_streak_start_date")
    private LocalDate currentStreakStartDate;

    @Column(name = "longest_streak_start_date")
    private LocalDate longestStreakStartDate;

    @Column(name = "longest_streak_end_date")
    private LocalDate longestStreakEndDate;

    @Column(name = "total_daily_goals_completed", nullable = false)
    @Builder.Default
    private int totalDailyGoalsCompleted = 0;

    @Column(name = "total_contributions", nullable = false)
    @Builder.Default
    private int totalContributions = 0;
}
