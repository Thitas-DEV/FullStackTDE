package com.unifan.FullStackTDE.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardEntryDTO {
    private int rank;
    private Integer userId;
    private String name;
    private String handle;
    private String department;
    private String initials;
    private int streakDays;
    @JsonProperty("isCurrentUser")
    private boolean isCurrentUser;
}
