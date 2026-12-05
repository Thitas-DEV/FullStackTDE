package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionReviewDTO {
    @NotNull(message = "Status da revisão é obrigatório")
    private QuestionStatus status;
}
