package com.example.ecommerce.service;

import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.response.AdminStatsDTO;
import com.example.ecommerce.dto.response.ProductSummaryDTO;
import com.example.ecommerce.repository.AfterSaleRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final List<String> ORDER_STATUSES = Arrays.asList(
            "PENDING", "PAID", "SHIPPED", "COMPLETED", "CANCELLED");

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final AfterSaleRepository afterSaleRepository;
    private final MerchantRepository merchantRepository;

    @Value("${inventory.low-stock-threshold:10}")
    private int lowStockThreshold;

    @Transactional(readOnly = true)
    public AdminStatsDTO getStats() {
        Map<String, Long> ordersByStatus = new LinkedHashMap<>();
        for (String status : ORDER_STATUSES) {
            ordersByStatus.put(status, orderRepository.countByStatus(status));
        }

        BigDecimal revenue = orderRepository.sumPaidRevenue();
        if (revenue == null) {
            revenue = BigDecimal.ZERO;
        }

        List<ProductSummaryDTO> lowStockItems = productRepository
                .findByDeletedFalseAndStockLessThanEqual(lowStockThreshold, PageRequest.of(0, 5))
                .getContent()
                .stream()
                .map(this::toProductSummary)
                .collect(Collectors.toList());

        return AdminStatsDTO.builder()
                .totalUsers(userRepository.countByDeletedFalseAndRole("USER"))
                .totalProducts(productRepository.countByDeletedFalse())
                .totalOrders(orderRepository.count())
                .totalRevenue(revenue)
                .pendingAfterSales(afterSaleRepository.countByStatus("PENDING"))
                .pendingMerchants(merchantRepository.countByStatus("PENDING"))
                .lowStockProducts(productRepository.countByDeletedFalseAndStockLessThanEqual(lowStockThreshold))
                .lowStockItems(lowStockItems)
                .ordersByStatus(ordersByStatus)
                .build();
    }

    private ProductSummaryDTO toProductSummary(Product product) {
        return ProductSummaryDTO.builder()
                .id(product.getId())
                .name(product.getName())
                .stock(product.getStock())
                .price(product.getPrice())
                .build();
    }
}
