package com.example.ecommerce.service;

import com.example.ecommerce.domain.Notification;
import com.example.ecommerce.domain.Order;
import com.example.ecommerce.dto.response.NotificationDTO;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.NotificationRepository;
import com.example.ecommerce.service.notify.SmsSender;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final NotificationRepository notificationRepository;
    private final SmsSender smsSender;

    @Value("${notification.sms.enabled:true}")
    private boolean smsEnabled;

    @Transactional
    public void notifyOrderEvent(Order order, String type, String title, String content) {
        Notification inApp = Notification.builder()
                .userId(order.getUserId())
                .type(type)
                .channel(Notification.CHANNEL_IN_APP)
                .title(title)
                .content(content)
                .orderId(order.getId())
                .phone(order.getPhone())
                .read(false)
                .build();
        notificationRepository.save(inApp);

        if (smsEnabled && order.getPhone() != null && !order.getPhone().isEmpty()) {
            smsSender.send(order.getPhone(), content);
            Notification smsRecord = Notification.builder()
                    .userId(order.getUserId())
                    .type(type)
                    .channel(Notification.CHANNEL_SMS)
                    .title(title)
                    .content(content)
                    .orderId(order.getId())
                    .phone(order.getPhone())
                    .read(true)
                    .build();
            notificationRepository.save(smsRecord);
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationDTO> getNotifications(Long userId, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDTO markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (!userId.equals(notification.getUserId())) {
            throw new ResourceNotFoundException("Notification", notificationId);
        }
        notification.setRead(true);
        return toDTO(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllReadByUserId(userId);
    }

    private NotificationDTO toDTO(Notification notification) {
        return NotificationDTO.builder()
                .id(notification.getId())
                .type(notification.getType())
                .channel(notification.getChannel())
                .title(notification.getTitle())
                .content(notification.getContent())
                .orderId(notification.getOrderId())
                .read(notification.getRead())
                .createdAt(notification.getCreatedAt().format(FORMATTER))
                .build();
    }
}
