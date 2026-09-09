package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.Shift;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SubjectDTO {
    private Integer id;
    
    @NotBlank
    private String name;
    
    @NotNull
    private Integer workload;
    
    private String description;
    
    @NotNull
    private Shift shift;
}
