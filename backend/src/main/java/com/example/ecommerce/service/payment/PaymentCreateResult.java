package com.example.ecommerce.service.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCreateResult {

    private String transactionId;

    private String paymentUrl;

    private String codeUrl;

    private BigDecimal amount;
}
