package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.GoalActionType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateDailyTargetDTO {
    @NotNull(message = "targetCount é obrigatório")
    @Min(value = 1, message = "A meta diária mínima é 1")
    @Max(value = 20, message = "A meta diária máxima é 20")
    private Integer targetCount;

    private GoalActionType actionType;

    private Integer subjectId;
}
