package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorProfessorDTO {
    private Integer id;
    private String name;
    private String email;
    private List<Integer> subjectIds;
    private List<String> subjectNames;
}
