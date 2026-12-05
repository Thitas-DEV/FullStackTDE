package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoalsSummaryResponseDTO {
    private GoalItemDTO dailyGoal;
    private List<GoalItemDTO> dailyGoals;
    private List<GoalItemDTO> weeklyGoals;
    private StreakDTO streak;
    private List<DailyHistoryItemDTO> last7Days;
    private List<MilestoneDTO> milestones;
}
