package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AfterSaleDTO {

    private Long id;
    private String orderId;
    private Long orderItemId;
    private Long productId;
    private String type;
    private String reason;
    private List<String> images;
    private BigDecimal refundAmount;
    private String status;
    private String reply;
    private String createdAt;
}
