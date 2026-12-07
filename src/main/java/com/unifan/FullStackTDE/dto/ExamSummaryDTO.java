package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamSummaryDTO {
    private Integer id;
    private String cohort;
    private String courseName;
    private String subjectName;
    private String examType;
    private String status;
    private BigDecimal maxScore;
    private int questionCount;
    private ZonedDateTime updatedAt;
}
