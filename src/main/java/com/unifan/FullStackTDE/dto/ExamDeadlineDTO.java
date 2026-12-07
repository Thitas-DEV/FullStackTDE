package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.ExamType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamDeadlineDTO {
    private Integer id;
    private Integer courseId;
    private String courseName;
    private String title;
    private String description;
    private String shiftScope;
    private ExamType examType;
    private ZonedDateTime dueAt;
    private Boolean active;
    private long submittedCount;
    private String createdByName;
    private ZonedDateTime createdAt;
}
