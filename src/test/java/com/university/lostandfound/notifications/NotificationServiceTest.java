package com.university.lostandfound.notifications;

import com.university.lostandfound.notifications.dto.SendNotificationRequest;
import com.university.lostandfound.notifications.dto.NotificationResponse;
import com.university.lostandfound.notifications.email.EmailService;
import com.university.lostandfound.notifications.entity.Notification;
import com.university.lostandfound.notifications.entity.NotificationChannel;
import com.university.lostandfound.notifications.entity.NotificationType;
import com.university.lostandfound.notifications.repository.NotificationRepository;
import com.university.lostandfound.notifications.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationService notificationService;

    private Notification savedNotification;

    @BeforeEach
    void setUp() {
        savedNotification = Notification.builder()
                .id(1L)
                .userId(10L)
                .type(NotificationType.ITEM_MATCH)
                .title("Match Found")
                .message("Your item may have been found.")
                .channel(NotificationChannel.IN_APP)
                .isRead(false)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void sendNotification_inApp_persistsAndReturnsResponse() {
        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotification);

        SendNotificationRequest req = new SendNotificationRequest();
        req.setUserId(10L);
        req.setType(NotificationType.ITEM_MATCH);
        req.setTitle("Match Found");
        req.setMessage("Your item may have been found.");
        req.setChannel(NotificationChannel.IN_APP);

        NotificationResponse response = notificationService.sendNotification(req);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.isRead()).isFalse();
        verifyNoInteractions(emailService);
    }

    @Test
    void sendNotification_emailChannel_callsEmailService() {
        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotification);

        SendNotificationRequest req = new SendNotificationRequest();
        req.setUserId(10L);
        req.setType(NotificationType.GENERAL);
        req.setTitle("Announcement");
        req.setMessage("Campus update.");
        req.setChannel(NotificationChannel.EMAIL);
        req.setRecipientEmail("student@university.edu");

        notificationService.sendNotification(req);

        verify(emailService).sendGenericEmail(
                eq("student@university.edu"), any(), any(), any());
    }

    @Test
    void markAsRead_wrongUser_throwsSecurityException() {
        savedNotification.setUserId(10L);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(savedNotification));

        assertThatThrownBy(() -> notificationService.markAsRead(1L, 99L))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void getUnreadCount_returnsCorrectCount() {
        when(notificationRepository.countByUserIdAndIsReadFalse(10L)).thenReturn(3L);

        assertThat(notificationService.getUnreadCount(10L)).isEqualTo(3L);
    }

    @Test
    void getNotificationsForUser_returnsMappedList() {
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(10L))
                .thenReturn(List.of(savedNotification));

        List<NotificationResponse> result = notificationService.getNotificationsForUser(10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Match Found");
    }
}
