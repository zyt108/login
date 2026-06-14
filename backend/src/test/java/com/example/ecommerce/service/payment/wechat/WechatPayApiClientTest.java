package com.example.ecommerce.service.payment.wechat;

import com.example.ecommerce.config.WechatPayProperties;
import com.example.ecommerce.service.payment.PaymentCreateResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WechatPayApiClientTest {

    private WechatPayApiClient apiClient;

    @BeforeEach
    void setUp() {
        WechatPayProperties properties = new WechatPayProperties();
        properties.setMode("simulated");
        apiClient = new WechatPayApiClient(properties, new WechatPaySigner(), new RestTemplate());
    }

    @Test
    void createNativeOrder_shouldReturnCodeUrl_inSimulatedMode() {
        PaymentCreateResult result = apiClient.createNativeOrder("WX123456", new BigDecimal("88.00"), "测试订单");

        assertThat(result.getCodeUrl()).contains("weixin://");
        assertThat(result.getTransactionId()).isEqualTo("WX123456");
    }

    @Test
    void parseNotify_shouldConfirmSimulatedPayment() {
        String xml = apiClient.buildSimulatedNotifyXml("WX999", new BigDecimal("10.00"));

        WechatPayNotifyResult notify = apiClient.parseNotify(xml);

        assertThat(notify.isSuccess()).isTrue();
        assertThat(notify.getOutTradeNo()).isEqualTo("WX999");
        assertThat(notify.getAmount()).isEqualByComparingTo("10.00");
    }

    @Test
    void parseNotify_shouldReturnFailure_whenResultCodeNotSuccess() {
        Map<String, String> params = new HashMap<>();
        params.put("return_code", "SUCCESS");
        params.put("result_code", "FAIL");
        String xml = WechatPayXmlUtils.toXml(params);

        WechatPayNotifyResult notify = apiClient.parseNotify(xml);

        assertThat(notify.isSuccess()).isFalse();
    }

    @Test
    void buildNotifyResponses_shouldContainExpectedCodes() {
        assertThat(apiClient.buildNotifySuccessResponse()).contains("SUCCESS");
        assertThat(apiClient.buildNotifyFailResponse("error")).contains("FAIL");
    }

    @Test
    void parseNotify_shouldThrow_onInvalidXml() {
        assertThatThrownBy(() -> apiClient.parseNotify("bad"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
