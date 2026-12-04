package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AuthDTO {
    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String password;

    private Boolean rememberMe;
}
