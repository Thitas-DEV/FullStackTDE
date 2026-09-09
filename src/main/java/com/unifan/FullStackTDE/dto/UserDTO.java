package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.User;

public record UserDTO(
    Integer id,
    String email,
    String name,
    String type
) {
    public UserDTO(User user) {
        this(
            user.getId(), 
            user.getEmail(), 
            user.getName(), 
            user.getRole() != null ? user.getRole().getName() : null
        );
    }
}