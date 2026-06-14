package com.example.ecommerce.service;

import com.example.ecommerce.domain.Notification;
import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Payment;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMaintenanceService {

    private static final String ORDER_STATUS_PENDING = "PENDING";
    private static final String ORDER_STATUS_CANCELLED = "CANCELLED";

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final ProductService productService;
    private final NotificationService notificationService;

    @Value("${order.pending-timeout-minutes:30}")
    private int pendingTimeoutMinutes;

    @Value("${payment.pending-timeout-minutes:15}")
    private int paymentTimeoutMinutes;

    @Scheduled(fixedDelayString = "${order.maintenance-interval-ms:60000}")
    @Transactional
    public void maintainOrdersAndPayments() {
        expirePendingPayments();
        cancelExpiredPendingOrders();
    }

    void cancelExpiredPendingOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(pendingTimeoutMinutes);
        List<Order> expiredOrders = orderRepository.findByStatusAndCreatedAtBefore(
                ORDER_STATUS_PENDING, deadline);
        for (Order order : expiredOrders) {
            cancelExpiredOrder(order);
        }
    }

    void expirePendingPayments() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(paymentTimeoutMinutes);
        List<Payment> expiredPayments = paymentRepository.findByStatusAndCreatedAtBefore(
                Payment.STATUS_PENDING, deadline);
        for (Payment payment : expiredPayments) {
            payment.setStatus(Payment.STATUS_FAILED);
            paymentRepository.save(payment);
            log.info("Payment expired: transactionId={}", payment.getTransactionId());
        }
    }

    private void cancelExpiredOrder(Order order) {
        for (OrderItem item : order.getItems()) {
            productService.increaseStock(item.getProductId(), item.getQuantity());
        }
        order.setStatus(ORDER_STATUS_CANCELLED);
        orderRepository.save(order);
        notificationService.notifyOrderEvent(order, Notification.TYPE_ORDER_CANCELLED,
                "订单已超时取消",
                "您的订单 " + order.getId() + " 因超时未支付已自动取消。");
        log.info("Order auto-cancelled: orderId={}", order.getId());
    }
}
