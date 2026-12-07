package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.NotificationDTO;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.Notification;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.NotificationType;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.NotificationRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZonedDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificationDTO> listMyNotifications(User user, boolean unreadOnly) {
        List<Notification> list = unreadOnly
                ? notificationRepository.findAllByRecipientIdAndReadFalseOrderByCreatedAtDesc(user.getId())
                : notificationRepository.findTop50ByRecipientIdOrderByCreatedAtDesc(user.getId());
        return list.stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        return notificationRepository.countByRecipientIdAndReadFalse(user.getId());
    }

    @Transactional
    public NotificationDTO markAsRead(Long id, User user) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificação não encontrada."));
        if (!notification.getRecipient().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para alterar esta notificação.");
        }
        if (!Boolean.TRUE.equals(notification.getRead())) {
            notification.setRead(true);
            notification.setReadAt(ZonedDateTime.now());
            notification = notificationRepository.save(notification);
        }
        return toDTO(notification);
    }

    @Transactional
    public int markAllAsRead(User user) {
        return notificationRepository.markAllAsReadByRecipientId(user.getId(), ZonedDateTime.now());
    }

    @Transactional
    public void deleteNotification(Long id, User user) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificação não encontrada."));
        if (!notification.getRecipient().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para remover esta notificação.");
        }
        notificationRepository.delete(notification);
    }

    @Transactional
    public void notifyUser(
            User recipient,
            User actor,
            NotificationType type,
            String title,
            String message,
            String actionUrl,
            Integer referenceId) {
        if (recipient == null) {
            return;
        }
        Notification notification = Notification.builder()
                .recipient(recipient)
                .actor(actor)
                .type(type)
                .title(title)
                .message(message)
                .actionUrl(actionUrl)
                .referenceId(referenceId)
                .read(false)
                .build();
        notificationRepository.save(notification);
    }

    @Transactional
    public void notifyCourseCoordinators(
            Course course,
            User actor,
            NotificationType type,
            String title,
            String message,
            String actionUrl,
            Integer referenceId) {
        if (course == null) {
            return;
        }
        List<User> coordinators = userRepository.findAllByCourseIdAndRoleWithSubjects(course.getId(), UserRole.COORDENADOR);
        for (User coordinator : coordinators) {
            if (actor != null && coordinator.getId().equals(actor.getId())) {
                continue;
            }
            notifyUser(coordinator, actor, type, title, message, actionUrl, referenceId);
        }
    }

    @Transactional
    public void notifyCourseProfessors(
            Course course,
            User actor,
            NotificationType type,
            String title,
            String message,
            String actionUrl,
            Integer referenceId) {
        if (course == null) {
            return;
        }
        List<User> professors = userRepository.findAllByCourseIdAndRoleWithSubjects(course.getId(), UserRole.PROFESSOR);
        if (professors.isEmpty()) {
            professors = userRepository.findAllByRoleOrderByNameAsc(UserRole.PROFESSOR);
        }
        for (User professor : professors) {
            if (actor != null && professor.getId().equals(actor.getId())) {
                continue;
            }
            notifyUser(professor, actor, type, title, message, actionUrl, referenceId);
        }
    }

    private NotificationDTO toDTO(Notification n) {
        return NotificationDTO.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .actionUrl(n.getActionUrl())
                .referenceId(n.getReferenceId())
                .actorName(n.getActor() != null ? n.getActor().getName() : "Sistema")
                .read(Boolean.TRUE.equals(n.getRead()))
                .readAt(n.getReadAt())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
