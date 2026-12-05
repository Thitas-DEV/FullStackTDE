package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class CreateInviteDTO {
    private Integer subjectId;

    @Min(1)
    @Max(90)
    private Integer expirationDays = 7;
}
