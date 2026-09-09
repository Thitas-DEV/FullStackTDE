package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.QuestionContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuestionAlternativeDTO {
    private Integer id;
    
    @NotBlank
    private String content;
    
    @NotNull
    private QuestionContentType contentType;
    
    @NotNull
    private Boolean correct;
}
