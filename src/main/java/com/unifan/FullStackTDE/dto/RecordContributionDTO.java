package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.GoalActionType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordContributionDTO {
    @NotNull(message = "actionType é obrigatório")
    private GoalActionType actionType;

    private Integer subjectId;

    private Integer referenceId;
}
