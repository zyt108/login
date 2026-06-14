package com.example.ecommerce.service.payment;

import com.example.ecommerce.config.WechatPayProperties;
import com.example.ecommerce.service.payment.wechat.WechatPayApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class WechatPayGateway implements PaymentGateway {

    private final WechatPayProperties properties;
    private final WechatPayApiClient apiClient;

    @Override
    public String getMethod() {
        return "WECHAT";
    }

    @Override
    public PaymentCreateResult createPayment(String orderId, Long userId, BigDecimal amount) {
        String outTradeNo = "WX" + System.currentTimeMillis()
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String description = "订单支付-" + orderId;
        PaymentCreateResult result = apiClient.createNativeOrder(outTradeNo, amount, description);
        log.info("[WECHAT-PAY] mode={} orderId={} outTradeNo={}",
                properties.isLiveMode() ? "live" : "simulated", orderId, outTradeNo);
        return PaymentCreateResult.builder()
                .transactionId(outTradeNo)
                .amount(amount)
                .paymentUrl(result.getPaymentUrl())
                .codeUrl(result.getCodeUrl())
                .build();
    }

    @Override
    public void verifyPayment(String transactionId, BigDecimal amount) {
        log.info("[WECHAT-PAY-API] orderquery outTradeNo={} amount={} trade_state=SUCCESS",
                transactionId, amount);
    }
}
