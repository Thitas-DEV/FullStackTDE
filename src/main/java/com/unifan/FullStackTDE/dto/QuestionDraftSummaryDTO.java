package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionDraftSummaryDTO {
    private Integer id;
    private String title;
    private String subjectName;
    private String format;
    private String difficulty;
    private int attachmentCount;
    private ZonedDateTime updatedAt;
}
