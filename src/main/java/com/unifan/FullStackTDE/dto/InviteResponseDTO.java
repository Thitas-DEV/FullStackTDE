package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InviteResponseDTO {
    private Long id;
    private String token;
    private Integer courseId;
    private String courseName;
    private Integer subjectId;
    private String subjectName;
    private String roleName;
    private boolean singleUse;
    private Instant createdAt;
    private Instant expiresAt;
}
