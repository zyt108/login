package com.example.ecommerce.service;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderExportServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderExportService orderExportService;

    @Test
    void exportAdminOrders_shouldIncludeHeaderAndRows() {
        Order order = buildOrder("ORD001", 1L, "PAID");
        when(orderRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")))
                .thenReturn(Collections.singletonList(order));

        byte[] csv = orderExportService.exportAdminOrders(null);
        String content = new String(csv, java.nio.charset.StandardCharsets.UTF_8);

        assertThat(content).contains("订单号,用户ID,状态");
        assertThat(content).contains("ORD001");
        assertThat(content).contains("PAID");
        assertThat(content).contains("商品Ax2");
    }

    @Test
    void exportMerchantOrders_shouldFilterByMerchant() {
        Order order = buildOrder("ORD002", 2L, "SHIPPED");
        when(orderRepository.findAllByMerchantProducts(9L, "SHIPPED"))
                .thenReturn(Collections.singletonList(order));

        byte[] csv = orderExportService.exportMerchantOrders(9L, "SHIPPED");
        String content = new String(csv, java.nio.charset.StandardCharsets.UTF_8);

        assertThat(content).contains("ORD002");
        assertThat(content).contains("SHIPPED");
    }

    private Order buildOrder(String id, Long userId, String status) {
        OrderItem item = OrderItem.builder()
                .productName("商品A")
                .quantity(2)
                .price(new BigDecimal("50.00"))
                .build();
        return Order.builder()
                .id(id)
                .userId(userId)
                .status(status)
                .totalAmount(new BigDecimal("100.00"))
                .address("北京市")
                .phone("13800138000")
                .trackingNo("SF123")
                .items(Arrays.asList(item))
                .createdAt(LocalDateTime.of(2026, 6, 11, 10, 0))
                .build();
    }
}
