package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorExamDecisionDTO {
    @NotBlank(message = "Decisão é obrigatória (APPROVED ou REJECTED).")
    private String status;
    private String feedback;
}
