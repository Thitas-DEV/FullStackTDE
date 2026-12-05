package com.unifan.FullStackTDE.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class UserResponseDTO {
    private Integer id;
    private String name;
    private String email;
    private Integer roleId;
    private String roleName;
    private List<Integer> courseIds;
    private String profilePicture;
}
