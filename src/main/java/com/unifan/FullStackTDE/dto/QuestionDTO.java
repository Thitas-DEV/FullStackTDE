package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.QuestionDifficulty;
import com.unifan.FullStackTDE.model.enums.QuestionExamModel;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.model.enums.QuestionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class QuestionDTO {
    private Integer id;
    
    @NotNull
    private Integer subjectId;
    
    @NotNull
    private Integer mainTopicId;
    
    private Set<Integer> subtopicIds;
    
    @NotNull
    private QuestionType questionType;
    
    @NotBlank
    private String enunciation;
    
    @NotNull
    private QuestionStatus questionStatus;
    
    @NotNull
    private QuestionDifficulty questionDifficulty;
    
    private QuestionExamModel questionExamModel;
    
    private List<QuestionAlternativeDTO> alternatives;
}
