package com.example.ecommerce.service.payment.wechat;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class WechatPaySigner {

    public String sign(Map<String, String> params, String apiKey) {
        String content = buildSignContent(params, apiKey);
        return md5Hex(content).toUpperCase();
    }

    public boolean verify(Map<String, String> params, String apiKey) {
        String sign = params.get("sign");
        if (sign == null || sign.isEmpty()) {
            return false;
        }
        Map<String, String> copy = new java.util.HashMap<>(params);
        copy.remove("sign");
        return sign.equalsIgnoreCase(sign(copy, apiKey));
    }

    String buildSignContent(Map<String, String> params, String apiKey) {
        List<String> keys = new ArrayList<>(params.keySet());
        Collections.sort(keys);
        StringBuilder builder = new StringBuilder();
        for (String key : keys) {
            String value = params.get(key);
            if (value == null || value.trim().isEmpty() || "sign".equals(key)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('&');
            }
            builder.append(key).append('=').append(value.trim());
        }
        builder.append("&key=").append(apiKey);
        return builder.toString();
    }

    private String md5Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 not available", e);
        }
    }
}
