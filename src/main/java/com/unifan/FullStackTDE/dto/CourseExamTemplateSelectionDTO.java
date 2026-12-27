package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseExamTemplateSelectionDTO {
    /**
     * ID do modelo de prova da universidade. Quando null, o curso volta a herdar o padrão institucional da universidade.
     */
    private Integer examTemplateId;
}
