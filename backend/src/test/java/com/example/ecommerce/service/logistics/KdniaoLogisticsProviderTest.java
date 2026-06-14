package com.example.ecommerce.service.logistics;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.dto.response.LogisticsDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class KdniaoLogisticsProviderTest {

    private final KdniaoLogisticsProvider provider = new KdniaoLogisticsProvider();

    @Test
    void query_shouldReturnKdniaoTraces_whenShipped() {
        Order order = Order.builder()
                .id("ORD001")
                .status("SHIPPED")
                .trackingNo("SF123456")
                .shippedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .build();

        LogisticsDTO logistics = provider.query(order);

        assertThat(logistics.getCarrier()).isEqualTo("顺丰速运");
        assertThat(logistics.getStatus()).isEqualTo("运输中");
        assertThat(logistics.getTraces()).isNotEmpty();
        assertThat(logistics.getTraces().get(0).getLocation()).contains("快递鸟");
    }

    @Test
    void query_shouldReturnSigned_whenCompleted() {
        Order order = Order.builder()
                .id("ORD002")
                .status("COMPLETED")
                .trackingNo("YT123456")
                .shippedAt(LocalDateTime.now().minusDays(2))
                .createdAt(LocalDateTime.now().minusDays(3))
                .updatedAt(LocalDateTime.now())
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .build();

        LogisticsDTO logistics = provider.query(order);

        assertThat(logistics.getStatus()).isEqualTo("已签收");
        assertThat(logistics.getCarrier()).isEqualTo("圆通速递");
        assertThat(logistics.getTraces()).hasSize(4);
    }
}
