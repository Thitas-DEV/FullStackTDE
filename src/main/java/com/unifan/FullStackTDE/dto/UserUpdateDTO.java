package com.unifan.FullStackTDE.dto;

import lombok.Data;

@Data
public class UserUpdateDTO {
    private String name;
    private String email;
    private String password;
    private String oldPassword; // for non-admins to change their own password
    private Integer roleId; // for admins to change someone's role
}
