package com.example.ecommerce.service.logistics;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.dto.response.LogisticsDTO;
import com.example.ecommerce.dto.response.LogisticsTraceDTO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Component
@ConditionalOnProperty(name = "logistics.provider", havingValue = "local")
public class LocalLogisticsProvider implements LogisticsProvider {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final String ORDER_STATUS_COMPLETED = "COMPLETED";

    @Override
    public LogisticsDTO query(Order order) {
        String shippedTime = order.getShippedAt() != null
                ? order.getShippedAt().format(FORMATTER) : order.getCreatedAt().format(FORMATTER);

        List<LogisticsTraceDTO> traces = Arrays.asList(
                LogisticsTraceDTO.builder()
                        .time(shippedTime)
                        .location("发货仓库")
                        .description("商家已发货，物流单号 " + order.getTrackingNo())
                        .build(),
                LogisticsTraceDTO.builder()
                        .time(shippedTime)
                        .location("转运中心")
                        .description("快件已到达转运中心")
                        .build()
        );

        if (ORDER_STATUS_COMPLETED.equals(order.getStatus())) {
            traces = Arrays.asList(
                    traces.get(0),
                    traces.get(1),
                    LogisticsTraceDTO.builder()
                            .time(order.getUpdatedAt().format(FORMATTER))
                            .location("收货地址")
                            .description("快件已签收")
                            .build()
            );
        }

        String carrier = order.getTrackingNo().startsWith("SF") ? "顺丰速运" : "默认快递";

        return LogisticsDTO.builder()
                .orderId(order.getId())
                .trackingNo(order.getTrackingNo())
                .carrier(carrier)
                .status(ORDER_STATUS_COMPLETED.equals(order.getStatus()) ? "已签收" : "运输中")
                .traces(traces)
                .build();
    }
}
