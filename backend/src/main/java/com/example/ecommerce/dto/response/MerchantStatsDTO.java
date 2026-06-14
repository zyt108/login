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
public class MerchantStatsDTO {

    private long productCount;

    private long orderCount;

    private BigDecimal totalRevenue;

    private long pendingAfterSales;
}
