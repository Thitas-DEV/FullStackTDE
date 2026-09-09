package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;

public record UserDTO(Long id,
    String email,
    String nome,
    UserRole tipo
) {
    public UserDTO(User user) {
        this(user.getId(), user.getEmail(), user.getNome(), user.getRole());
    }
}