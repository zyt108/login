package com.example.ecommerce.service.payment;

import com.example.ecommerce.config.WechatPayProperties;
import com.example.ecommerce.service.payment.wechat.WechatPayApiClient;
import com.example.ecommerce.service.payment.wechat.WechatPaySigner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class WechatPayGatewayTest {

    private WechatPayGateway gateway;

    @BeforeEach
    void setUp() {
        WechatPayProperties properties = new WechatPayProperties();
        properties.setMode("simulated");
        WechatPayApiClient apiClient = new WechatPayApiClient(properties, new WechatPaySigner(), new RestTemplate());
        gateway = new WechatPayGateway(properties, apiClient);
    }

    @Test
    void createPayment_shouldReturnWechatCodeUrl() {
        PaymentCreateResult result = gateway.createPayment("ORD001", 1L, new BigDecimal("99.00"));

        assertThat(result.getTransactionId()).startsWith("WX");
        assertThat(result.getCodeUrl()).contains("weixin://");
    }

    @Test
    void verifyPayment_shouldNotThrow() {
        gateway.verifyPayment("WX123", new BigDecimal("1.00"));
    }
}
