package com.example.ecommerce.service.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Component
public class AlipayPayGateway implements PaymentGateway {

    @Override
    public String getMethod() {
        return "ALIPAY";
    }

    @Override
    public PaymentCreateResult createPayment(String orderId, Long userId, BigDecimal amount) {
        String transactionId = "ALI" + System.currentTimeMillis()
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        log.info("[ALIPAY-API] trade.create orderId={} userId={} amount={} txn={}",
                orderId, userId, amount, transactionId);
        return PaymentCreateResult.builder()
                .transactionId(transactionId)
                .paymentUrl("https://openapi.alipay.com/mock/gateway?txn=" + transactionId)
                .amount(amount)
                .build();
    }

    @Override
    public void verifyPayment(String transactionId, BigDecimal amount) {
        log.info("[ALIPAY-API] trade.query txn={} amount={} trade_status=TRADE_SUCCESS",
                transactionId, amount);
    }
}
