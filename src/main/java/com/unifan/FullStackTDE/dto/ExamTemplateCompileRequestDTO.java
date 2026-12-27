package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamTemplateCompileRequestDTO {

    private String name;
    private String code;
    private String institutionName;
    private String courseName;
    private String paperSize;
    private Integer columnsCount;
    private Integer fontSizePt;
    private String headerInstructions;
    private boolean includeAnswerSheet;
    private boolean includeGradingRubric;
    private List<String> enabledQuestionPresets;

    @NotBlank(message = "O código LaTeX é obrigatório para compilar o PDF modelo")
    private String latexSource;

    private String layoutConfig;
}
