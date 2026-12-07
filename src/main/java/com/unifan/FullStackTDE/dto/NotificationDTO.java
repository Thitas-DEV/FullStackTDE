package com.unifan.FullStackTDE.dto;

import com.unifan.FullStackTDE.model.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDTO {
    private Long id;
    private NotificationType type;
    private String title;
    private String message;
    private String actionUrl;
    private Integer referenceId;
    private String actorName;
    private Boolean read;
    private ZonedDateTime readAt;
    private ZonedDateTime createdAt;
}
