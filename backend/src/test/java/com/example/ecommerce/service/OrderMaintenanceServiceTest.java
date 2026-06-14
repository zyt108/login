package com.example.ecommerce.service;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Payment;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderMaintenanceServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ProductService productService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private OrderMaintenanceService orderMaintenanceService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(orderMaintenanceService, "pendingTimeoutMinutes", 30);
        ReflectionTestUtils.setField(orderMaintenanceService, "paymentTimeoutMinutes", 15);
    }

    @Test
    void maintainOrdersAndPayments_shouldCancelExpiredOrder() {
        OrderItem item = OrderItem.builder().productId(1L).quantity(2).build();
        Order order = Order.builder()
                .id("ORD001")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("10"))
                .address("a")
                .phone("138")
                .items(Collections.singletonList(item))
                .createdAt(LocalDateTime.now().minusHours(2))
                .build();
        when(orderRepository.findByStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(Collections.singletonList(order));
        when(paymentRepository.findByStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(Collections.emptyList());

        orderMaintenanceService.maintainOrdersAndPayments();

        verify(productService).increaseStock(1L, 2);
        verify(orderRepository).save(order);
    }

    @Test
    void maintainOrdersAndPayments_shouldExpirePayment() {
        Payment payment = Payment.builder()
                .transactionId("WX001")
                .status(Payment.STATUS_PENDING)
                .createdAt(LocalDateTime.now().minusHours(1))
                .build();
        when(orderRepository.findByStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(Collections.emptyList());
        when(paymentRepository.findByStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(Collections.singletonList(payment));

        orderMaintenanceService.maintainOrdersAndPayments();

        verify(paymentRepository).save(payment);
    }
}
