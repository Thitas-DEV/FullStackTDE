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
public class QuestionStudioDTO {
    private Integer id;
    private String status; // "draft" | "await_revision" | "approved" | "reject" | "outdated"
    private String title;
    private String stem;

    private Integer subjectId;
    private String subjectName;
    private List<Integer> subtopicIds;

    private String bloomLevel; // "remember" | "understand" | "apply" | "analyze" | "evaluate" | "create"
    private String difficulty; // "easy" | "medium" | "hard" | "challenging"
    private String format;     // "single-choice" | "multi-select" | "free-proof" | "numerical"

    private List<AlternativePayload> alternatives;
    private FreeProofPayload freeProof;
    private NumericalPayload numerical;
    private List<AttachmentPayload> attachments;

    private ZonedDateTime createdAt;
    private ZonedDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AlternativePayload {
        private String label;
        private String expression;
        private String rationale;
        private Boolean isCorrect;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FreeProofPayload {
        private String expectedSolution;
        private String gradingRubric;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NumericalPayload {
        private String expectedValue;
        private String tolerance;
        private String unit;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentPayload {
        private String clientId;
        private String fileName;
        private String contentType;
        private Long sizeBytes;
        private String caption;
        private String storageKey;
        private String url;
    }
}
