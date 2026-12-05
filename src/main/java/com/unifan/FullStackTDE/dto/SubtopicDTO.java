package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubtopicDTO {
    private Integer id;

    @NotBlank(message = "Nome do subtópico é obrigatório.")
    @Size(max = 150, message = "Nome do subtópico deve ter no máximo 150 caracteres.")
    private String name;
}
