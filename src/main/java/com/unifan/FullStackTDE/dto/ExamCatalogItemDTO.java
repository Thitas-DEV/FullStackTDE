package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamCatalogItemDTO {
    private Integer courseId;
    private String courseName;
    private Integer subjectId;
    private String subjectName;
    private String subjectShift;
}
