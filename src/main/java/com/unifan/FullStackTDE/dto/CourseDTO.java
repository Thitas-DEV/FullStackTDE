package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.ClassFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CourseDTO {
    private Integer id;
    
    @NotBlank
    private String name;
    
    private String description;
    
    @NotNull
    private ClassFormat classFormat;

    private Integer examTemplateId;

    private String examTemplateName;

    private String examTemplateCode;
}
