package com.example.ecommerce.service.payment;

import java.math.BigDecimal;

public interface PaymentGateway {

    String getMethod();

    PaymentCreateResult createPayment(String orderId, Long userId, BigDecimal amount);

    void verifyPayment(String transactionId, BigDecimal amount);
}
