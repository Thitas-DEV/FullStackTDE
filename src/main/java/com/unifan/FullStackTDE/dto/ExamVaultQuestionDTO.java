package com.unifan.FullStackTDE.dto;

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
public class ExamVaultQuestionDTO {
    private Integer id;
    private String uid;
    private String title;
    private String summary;
    private String stem;
    private Integer subjectId;
    private String subjectName;
    private String format;     // "single-choice" | "multi-select" | "free-proof" | "numerical"
    private String difficulty; // "easy" | "medium" | "hard" | "challenging"
    private String bloomLevel; // "remember" | "understand" | "apply" | "analyze" | "evaluate" | "create"
    private String status;     // "approved" | "reject" | "await_revision"
    private List<String> subtopics;
    private List<AlternativeItem> alternatives;
    private List<AttachmentItem> attachments;
    private String numericalUnit;
    private long usedInExamsCount;
    private String authorName;
    private ZonedDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AlternativeItem {
        private String label;
        private String expression;
        private Boolean isCorrect;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentItem {
        private String clientId;
        private String fileName;
        private String caption;
        private String url;
    }
}
