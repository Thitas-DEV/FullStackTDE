package com.unifan.FullStackTDE.dto;

import lombok.Data;
import lombok.Builder;

@Data
@Builder
public class UserResponseDTO {
    private Integer id;
    private String name;
    private String email;
    private String roleName;
}
