package com.unifan.FullStackTDE.dto;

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
public class CoordinatorExamReviewDTO {
    private Integer id;
    private Integer courseId;
    private String courseName;
    private Integer subjectId;
    private String subjectName;
    private String subjectShift;
    private String examType;
    private String cohort;
    private String shift;
    private String status; // "pending" | "approved" | "rejected"
    private BigDecimal maxScore;
    private String professorName;
    private String professorHandle;
    private String reviewFeedback;
    private String reviewedByName;
    private ZonedDateTime reviewedAt;
    private Integer revisionCount;
    private Integer deadlineId;
    private String deadlineTitle;
    private ZonedDateTime deadlineDueAt;
    private Boolean submittedLate;
    private ZonedDateTime updatedAt;
    private List<ReviewQuestionItem> questions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewQuestionItem {
        private Integer id;
        private String code;
        private String title;
        private String topic;
        private String format;
        private BigDecimal points;
        private String statement;
        private List<ReviewAlternativeItem> alternatives;
        private List<ReviewAttachmentItem> attachments;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewAlternativeItem {
        private String letter;
        private String content;
        private Boolean isCorrect;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewAttachmentItem {
        private String clientId;
        private String fileName;
        private String caption;
        private String url;
    }
}
