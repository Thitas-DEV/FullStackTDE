package com.unifan.FullStackTDE.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UserUpdateDTO {
    private String name;

    @Email(message = "E-mail inválido")
    private String email;

    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres")
    private String password;

    private String oldPassword; // for non-admins to change their own password
    private Integer roleId; // for admins to change someone's role
    private List<Integer> courseIds; // for admins to allocate courses to coordinators/users
}
