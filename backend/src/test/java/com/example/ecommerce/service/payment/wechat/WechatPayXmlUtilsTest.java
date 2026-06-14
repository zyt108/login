package com.example.ecommerce.service.payment.wechat;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WechatPayXmlUtilsTest {

    @Test
    void toXml_andFromXml_shouldRoundTrip() {
        Map<String, String> params = new HashMap<>();
        params.put("return_code", "SUCCESS");
        params.put("out_trade_no", "WX123");

        String xml = WechatPayXmlUtils.toXml(params);
        Map<String, String> parsed = WechatPayXmlUtils.fromXml(xml);

        assertThat(parsed.get("return_code")).isEqualTo("SUCCESS");
        assertThat(parsed.get("out_trade_no")).isEqualTo("WX123");
    }

    @Test
    void toXml_shouldSkipNullValues() {
        Map<String, String> params = new HashMap<>();
        params.put("return_code", "SUCCESS");
        params.put("err_code_des", null);

        String xml = WechatPayXmlUtils.toXml(params);

        assertThat(xml).contains("return_code");
        assertThat(xml).doesNotContain("err_code_des");
    }

    @Test
    void fromXml_shouldThrow_onInvalidPayload() {
        assertThatThrownBy(() -> WechatPayXmlUtils.fromXml("not-xml"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid WeChat XML");
    }
}
