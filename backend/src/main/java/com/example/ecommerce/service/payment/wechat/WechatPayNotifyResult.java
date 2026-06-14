package com.example.ecommerce.service.payment.wechat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WechatPayNotifyResult {

    private String outTradeNo;

    private String wechatTransactionId;

    private BigDecimal amount;

    private boolean success;
}
