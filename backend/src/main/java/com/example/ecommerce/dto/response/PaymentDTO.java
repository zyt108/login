package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDTO {

    private Long id;
    private String orderId;
    private BigDecimal amount;
    private String paymentMethod;
    private String transactionId;
    private String status;
    private String paymentUrl;

    private String codeUrl;

    private String createdAt;
}
