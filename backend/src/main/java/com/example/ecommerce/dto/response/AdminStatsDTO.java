package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminStatsDTO {

    private long totalUsers;

    private long totalProducts;

    private long totalOrders;

    private BigDecimal totalRevenue;

    private long pendingAfterSales;

    private long pendingMerchants;

    private long lowStockProducts;

    private Map<String, Long> ordersByStatus;

    private java.util.List<ProductSummaryDTO> lowStockItems;
}
