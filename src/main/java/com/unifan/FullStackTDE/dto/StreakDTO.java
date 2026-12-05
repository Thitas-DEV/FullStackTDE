package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreakDTO {
    private int currentDays;
    private int longestDays;
    private boolean completedToday;
    private LocalDate lastCompletedDate;
    private LocalDate currentStreakStartDate;
    private LocalDate longestStreakStartDate;
    private LocalDate longestStreakEndDate;
    private int totalDailyGoalsCompleted;
    private int totalContributions;
    private long weeklyActionsCount;
    private int activeDaysThisMonth;
}
