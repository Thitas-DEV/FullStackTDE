package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionTemplateDTO {
    private Integer id;

    @NotBlank(message = "Nome do modelo é obrigatório.")
    @Size(max = 120, message = "Nome do modelo deve ter no máximo 120 caracteres.")
    private String name;

    @Size(max = 80, message = "Categoria deve ter no máximo 80 caracteres.")
    private String category;

    @Size(max = 300, message = "Descrição deve ter no máximo 300 caracteres.")
    private String description;

    @NotBlank(message = "Corpo do modelo é obrigatório.")
    private String body;

    private Boolean isDefault;
    private ZonedDateTime updatedAt;
}
