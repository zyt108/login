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
public class OrderDTO {

    private String id;

    private Long userId;

    private String status;

    private BigDecimal totalAmount;

    private String address;

    private String phone;

    private String remark;

    private String trackingNo;

    private String shippedAt;

    private List<OrderItemDTO> items;

    private String createdAt;
}
