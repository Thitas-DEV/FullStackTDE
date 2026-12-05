package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContributionRecordedResponseDTO {
    private String message;
    private boolean contributionRecorded;
    private boolean dailyGoalCompletedNow;
    private GoalsSummaryResponseDTO summary;
}
