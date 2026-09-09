package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.ExamType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ExamDTO {
    private Integer id;
    
    @NotNull
    private Integer courseId;
    
    @NotNull
    private Integer subjectId;
    
    @NotNull
    private ExamType type;
    
    @NotNull
    private Integer semester;

    @NotNull
    private Integer value;
    
    @NotNull
    private Integer mcqCount; // Multiple Choice Questions Count
    
    @NotNull
    private Integer openQuestionsCount; // Discursive Questions Count
    
    // A list of IDs of the questions that should be associated with this exam
    private List<Integer> questionIds;
}
