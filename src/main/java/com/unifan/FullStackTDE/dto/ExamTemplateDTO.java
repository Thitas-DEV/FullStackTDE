package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamTemplateDTO {

    private Integer id;

    @NotBlank(message = "O código do modelo é obrigatório")
    @Size(max = 60, message = "O código deve ter no máximo 60 caracteres")
    private String code;

    @NotBlank(message = "O nome do modelo é obrigatório")
    @Size(max = 160, message = "O nome deve ter no máximo 160 caracteres")
    private String name;

    private String description;

    @Size(max = 60)
    private String category;

    @Size(max = 20)
    private String paperSize;

    @Min(1)
    @Max(2)
    private Integer columnsCount;

    @Min(8)
    @Max(18)
    private Integer fontSizePt;

    @Size(max = 180)
    private String institutionName;

    private String headerInstructions;

    @NotBlank(message = "O código-fonte LaTeX é obrigatório")
    private String latexSource;

    private String layoutConfig;

    private List<String> enabledQuestionPresets;

    private boolean includeAnswerSheet;

    private boolean includeGradingRubric;

    private boolean active;

    private boolean universityDefault;

    private String createdByName;

    private ZonedDateTime createdAt;

    private ZonedDateTime updatedAt;
}
