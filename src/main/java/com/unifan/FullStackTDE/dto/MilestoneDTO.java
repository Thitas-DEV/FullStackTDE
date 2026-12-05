package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MilestoneDTO {
    private String code;
    private String title;
    private String description;
    private int current;
    private int target;
    private int progressPercent;
    private boolean unlocked;
}
