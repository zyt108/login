package com.example.ecommerce.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "payment.wechat")
public class WechatPayProperties {

    /**
     * simulated: 本地模拟；live: 调用微信统一下单 API（需配置商户参数）.
     */
    private String mode = "simulated";

    private String appId = "";

    private String mchId = "";

    private String apiKey = "";

    private String notifyUrl = "http://localhost:8081/api/v1/payments/wechat/notify";

    public boolean isLiveMode() {
        return "live".equalsIgnoreCase(mode)
                && appId != null && !appId.trim().isEmpty()
                && mchId != null && !mchId.trim().isEmpty()
                && apiKey != null && !apiKey.trim().isEmpty();
    }
}
