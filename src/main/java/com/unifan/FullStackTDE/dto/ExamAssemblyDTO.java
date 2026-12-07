package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.ExamStatus;
import com.unifan.FullStackTDE.model.enums.ExamType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamAssemblyDTO {
    private Integer id;
    private Integer courseId;
    private String courseName;
    private Integer subjectId;
    private String subjectName;
    private String cohort;
    private String shift;
    private String targetDate; // YYYY-MM-DD
    private Integer semester;
    private ExamType examType;
    private ExamStatus status;
    private BigDecimal maxScore;
    private Integer deadlineId;
    private String deadlineTitle;
    private ZonedDateTime deadlineDueAt;
    private String reviewFeedback;
    private String reviewedByName;
    private ZonedDateTime reviewedAt;
    private ZonedDateTime approvedAt;
    private Integer revisionCount;
    private List<AssemblyQuestionItem> items;
    private ZonedDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssemblyQuestionItem {
        private Integer questionId;
        private Integer questionOrder;
        private BigDecimal score;
        private ExamVaultQuestionDTO question;
    }
}
