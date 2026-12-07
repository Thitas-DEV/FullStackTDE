package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.ExamType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamDeadlineRequestDTO {
    @NotBlank(message = "Título do prazo é obrigatório.")
    private String title;

    private String description;

    private String shiftScope;

    private ExamType examType;

    @NotNull(message = "Data e hora limite são obrigatórias.")
    private ZonedDateTime dueAt;

    private Boolean active;
}
