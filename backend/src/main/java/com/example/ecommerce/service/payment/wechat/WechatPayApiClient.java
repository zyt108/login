package com.example.ecommerce.service.payment.wechat;

import com.example.ecommerce.config.WechatPayProperties;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.service.payment.PaymentCreateResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class WechatPayApiClient {

    private static final String UNIFIED_ORDER_URL = "https://api.mch.weixin.qq.com/pay/unifiedorder";

    private final WechatPayProperties properties;
    private final WechatPaySigner signer;
    private final RestTemplate restTemplate;

    public WechatPayApiClient(WechatPayProperties properties, WechatPaySigner signer,
                              @Qualifier("wechatPayRestTemplate") RestTemplate restTemplate) {
        this.properties = properties;
        this.signer = signer;
        this.restTemplate = restTemplate;
    }

    public PaymentCreateResult createNativeOrder(String outTradeNo, BigDecimal amount, String description) {
        if (properties.isLiveMode()) {
            return createLiveNativeOrder(outTradeNo, amount, description);
        }
        return createSimulatedNativeOrder(outTradeNo, amount);
    }

    public WechatPayNotifyResult parseNotify(String xmlBody) {
        Map<String, String> params = WechatPayXmlUtils.fromXml(xmlBody);
        if (!"SUCCESS".equals(params.get("return_code")) || !"SUCCESS".equals(params.get("result_code"))) {
            return WechatPayNotifyResult.builder().success(false).build();
        }

        if (properties.isLiveMode() && !signer.verify(params, properties.getApiKey())) {
            throw new BusinessException("微信回调签名校验失败");
        }

        String totalFee = params.get("total_fee");
        BigDecimal amount = totalFee == null ? BigDecimal.ZERO
                : new BigDecimal(totalFee).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        return WechatPayNotifyResult.builder()
                .success(true)
                .outTradeNo(params.get("out_trade_no"))
                .wechatTransactionId(params.get("transaction_id"))
                .amount(amount)
                .build();
    }

    public String buildNotifySuccessResponse() {
        Map<String, String> params = new HashMap<>();
        params.put("return_code", "SUCCESS");
        params.put("return_msg", "OK");
        return WechatPayXmlUtils.toXml(params);
    }

    public String buildNotifyFailResponse(String message) {
        Map<String, String> params = new HashMap<>();
        params.put("return_code", "FAIL");
        params.put("return_msg", message);
        return WechatPayXmlUtils.toXml(params);
    }

    public String buildSimulatedNotifyXml(String outTradeNo, BigDecimal amount) {
        Map<String, String> params = new HashMap<>();
        params.put("return_code", "SUCCESS");
        params.put("result_code", "SUCCESS");
        params.put("out_trade_no", outTradeNo);
        params.put("transaction_id", "420000" + System.currentTimeMillis());
        params.put("total_fee", String.valueOf(toFen(amount)));
        if (properties.isLiveMode()) {
            params.put("sign", signer.sign(params, properties.getApiKey()));
        } else {
            params.put("sign", "SIMULATED_SIGN");
        }
        return WechatPayXmlUtils.toXml(params);
    }

    private PaymentCreateResult createSimulatedNativeOrder(String outTradeNo, BigDecimal amount) {
        String codeUrl = "weixin://wxpay/bizpayurl?pr=SIM_" + outTradeNo;
        log.info("[WECHAT-PAY-API] simulated unifiedorder outTradeNo={} amount={} codeUrl={}",
                outTradeNo, amount, codeUrl);
        return PaymentCreateResult.builder()
                .transactionId(outTradeNo)
                .amount(amount)
                .codeUrl(codeUrl)
                .paymentUrl(codeUrl)
                .build();
    }

    private PaymentCreateResult createLiveNativeOrder(String outTradeNo, BigDecimal amount, String description) {
        Map<String, String> params = new HashMap<>();
        params.put("appid", properties.getAppId());
        params.put("mch_id", properties.getMchId());
        params.put("nonce_str", UUID.randomUUID().toString().replace("-", ""));
        params.put("body", description);
        params.put("out_trade_no", outTradeNo);
        params.put("total_fee", String.valueOf(toFen(amount)));
        params.put("spbill_create_ip", "127.0.0.1");
        params.put("notify_url", properties.getNotifyUrl());
        params.put("trade_type", "NATIVE");
        params.put("sign", signer.sign(params, properties.getApiKey()));

        String requestXml = WechatPayXmlUtils.toXml(params);
        log.info("[WECHAT-PAY-API] unifiedorder request outTradeNo={}", outTradeNo);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        ResponseEntity<String> response = restTemplate.postForEntity(
                UNIFIED_ORDER_URL, new HttpEntity<>(requestXml, headers), String.class);

        Map<String, String> result = WechatPayXmlUtils.fromXml(response.getBody());
        if (!"SUCCESS".equals(result.get("return_code")) || !"SUCCESS".equals(result.get("result_code"))) {
            String err = result.getOrDefault("err_code_des", result.get("return_msg"));
            throw new BusinessException("微信统一下单失败: " + err);
        }
        if (!signer.verify(result, properties.getApiKey())) {
            throw new BusinessException("微信统一下单响应签名校验失败");
        }

        String codeUrl = result.get("code_url");
        log.info("[WECHAT-PAY-API] unifiedorder success outTradeNo={} prepayId={}",
                outTradeNo, result.get("prepay_id"));

        return PaymentCreateResult.builder()
                .transactionId(outTradeNo)
                .amount(amount)
                .codeUrl(codeUrl)
                .paymentUrl(codeUrl)
                .build();
    }

    private int toFen(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();
    }
}
