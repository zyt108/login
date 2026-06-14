package com.example.ecommerce.service;

import com.example.ecommerce.domain.Notification;
import com.example.ecommerce.domain.Order;
import com.example.ecommerce.repository.NotificationRepository;
import com.example.ecommerce.service.notify.SmsSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private SmsSender smsSender;

    @InjectMocks
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(notificationService, "smsEnabled", true);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            notification.setId(1L);
            notification.setCreatedAt(LocalDateTime.now());
            return notification;
        });
    }

    @Test
    void notifyOrderEvent_shouldSaveInAppAndSendSms() {
        Order order = buildOrder();

        notificationService.notifyOrderEvent(order, Notification.TYPE_ORDER_PAID,
                "支付成功", "您的订单 ORD001 已支付成功。");

        verify(smsSender).send("13800138000", "您的订单 ORD001 已支付成功。");
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    void notifyOrderEvent_shouldSkipSms_whenDisabled() {
        ReflectionTestUtils.setField(notificationService, "smsEnabled", false);
        Order order = buildOrder();

        notificationService.notifyOrderEvent(order, Notification.TYPE_ORDER_SHIPPED,
                "已发货", "物流单号 SF123");

        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    void getUnreadCount_shouldReturnCount() {
        when(notificationRepository.countByUserIdAndReadFalse(1L)).thenReturn(3L);

        assertThat(notificationService.getUnreadCount(1L)).isEqualTo(3L);
    }

    @Test
    void markAllAsRead_shouldDelegateToRepository() {
        when(notificationRepository.markAllReadByUserId(1L)).thenReturn(5);

        assertThat(notificationService.markAllAsRead(1L)).isEqualTo(5);
    }

    private Order buildOrder() {
        return Order.builder()
                .id("ORD001")
                .userId(1L)
                .status("PAID")
                .phone("13800138000")
                .totalAmount(new BigDecimal("99.00"))
                .address("地址")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
