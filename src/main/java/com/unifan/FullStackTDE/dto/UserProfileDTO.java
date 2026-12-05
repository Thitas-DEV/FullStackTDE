package com.unifan.FullStackTDE.dto;

import lombok.Builder;
import lombok.Data;

import java.time.ZonedDateTime;
import java.util.List;

@Data
@Builder
public class UserProfileDTO {
    private Integer id;
    private String name;
    private String email;
    private Integer roleId;
    private String roleName;
    private ZonedDateTime createdAt;
    private List<AllocatedCourseDTO> allocatedCourses;
    private long authoredQuestionsCount;
    private long approvedQuestionsCount;
    private long pendingQuestionsCount;
    private String profilePicture;

    @Data
    @Builder
    public static class AllocatedCourseDTO {
        private Integer id;
        private String code;
        private String name;
        private List<String> shifts;
        private String role;
    }
}