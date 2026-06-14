package com.example.ecommerce.service.payment.wechat;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WechatPaySignerTest {

    private final WechatPaySigner signer = new WechatPaySigner();

    @Test
    void sign_shouldBeDeterministic() {
        Map<String, String> params = new HashMap<>();
        params.put("appid", "wx123");
        params.put("mch_id", "1900000109");
        params.put("nonce_str", "abc");
        params.put("body", "test");

        String sign1 = signer.sign(params, "test-api-key");
        String sign2 = signer.sign(params, "test-api-key");

        assertThat(sign1).isEqualTo(sign2);
        assertThat(signer.verify(params, "test-api-key")).isFalse();
        params.put("sign", sign1);
        assertThat(signer.verify(params, "test-api-key")).isTrue();
    }
}
