package com.example.ecommerce.service.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentGatewayRegistryTest {

    private PaymentGatewayRegistry registry;

    @BeforeEach
    void setUp() {
        PaymentGateway wechatGateway = new PaymentGateway() {
            @Override
            public String getMethod() {
                return "WECHAT";
            }

            @Override
            public PaymentCreateResult createPayment(String orderId, Long userId, BigDecimal amount) {
                return PaymentCreateResult.builder().transactionId("WXMOCK").build();
            }

            @Override
            public void verifyPayment(String transactionId, BigDecimal amount) {
            }
        };
        registry = new PaymentGatewayRegistry(Arrays.asList(wechatGateway, new AlipayPayGateway()));
        registry.init();
    }

    @Test
    void getGateway_shouldReturnWechatGateway() {
        PaymentGateway gateway = registry.getGateway("WECHAT");
        assertThat(gateway.getMethod()).isEqualTo("WECHAT");
    }

    @Test
    void getGateway_shouldThrow_whenUnsupported() {
        assertThatThrownBy(() -> registry.getGateway("CARD"))
                .isInstanceOf(com.example.ecommerce.exception.BusinessException.class)
                .hasMessage("不支持的支付方式");
    }

    @Test
    void alipayGateway_shouldCreatePaymentWithMockUrl() {
        AlipayPayGateway gateway = new AlipayPayGateway();
        PaymentCreateResult result = gateway.createPayment("ORD001", 1L, new BigDecimal("99.00"));

        assertThat(result.getTransactionId()).startsWith("ALI");
        assertThat(result.getPaymentUrl()).contains("openapi.alipay.com");
    }
}
