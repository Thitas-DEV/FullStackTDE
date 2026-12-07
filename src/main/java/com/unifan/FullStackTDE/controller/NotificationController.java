package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.NotificationDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationDTO>> listMyNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(notificationService.listMyNotifications(loggedInUser, unreadOnly));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(@AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(loggedInUser)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationDTO> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(notificationService.markAsRead(id, loggedInUser));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(@AuthenticationPrincipal User loggedInUser) {
        int updated = notificationService.markAllAsRead(loggedInUser);
        return ResponseEntity.ok(Map.of("updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiMessageResponse> deleteNotification(
            @PathVariable Long id,
            @AuthenticationPrincipal User loggedInUser) {
        notificationService.deleteNotification(id, loggedInUser);
        return ResponseEntity.ok(ApiMessageResponse.of("Notificação removida com sucesso", id));
    }
}
