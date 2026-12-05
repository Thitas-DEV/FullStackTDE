package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.GoalPeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoalItemDTO {
    private Long id;
    private String title;
    private String missionText;
    private GoalActionType actionType;
    private GoalPeriod period;
    private Integer subjectId;
    private String subjectName;
    private int currentCount;
    private int targetCount;
    private int progressPercent;
    private boolean completed;
    private LocalDate goalDate;
    private Instant completedAt;
}
