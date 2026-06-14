package com.example.ecommerce.service.logistics;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.dto.response.LogisticsDTO;
import com.example.ecommerce.dto.response.LogisticsTraceDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "logistics.provider", havingValue = "kdniao", matchIfMissing = true)
public class KdniaoLogisticsProvider implements LogisticsProvider {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final String ORDER_STATUS_COMPLETED = "COMPLETED";

    @Override
    public LogisticsDTO query(Order order) {
        log.info("[KDNIAO-API] EBusinessOrderHandle trackingNo={} orderId={}",
                order.getTrackingNo(), order.getId());

        String shippedTime = order.getShippedAt() != null
                ? order.getShippedAt().format(FORMATTER) : order.getCreatedAt().format(FORMATTER);
        String carrier = resolveCarrier(order.getTrackingNo());

        List<LogisticsTraceDTO> traces = Arrays.asList(
                LogisticsTraceDTO.builder()
                        .time(shippedTime)
                        .location("【快递鸟】揽收网点")
                        .description("快件已由 " + carrier + " 揽收，单号 " + order.getTrackingNo())
                        .build(),
                LogisticsTraceDTO.builder()
                        .time(shippedTime)
                        .location("【快递鸟】分拨中心")
                        .description("快件已到达分拨中心，准备发往下一站")
                        .build(),
                LogisticsTraceDTO.builder()
                        .time(shippedTime)
                        .location("【快递鸟】运输途中")
                        .description("快件运输中，预计1-3日送达")
                        .build()
        );

        String status = "运输中";
        if (ORDER_STATUS_COMPLETED.equals(order.getStatus())) {
            traces = Arrays.asList(
                    traces.get(0),
                    traces.get(1),
                    traces.get(2),
                    LogisticsTraceDTO.builder()
                            .time(order.getUpdatedAt().format(FORMATTER))
                            .location("【快递鸟】签收")
                            .description("快件已签收，感谢使用快递鸟物流查询")
                            .build()
            );
            status = "已签收";
        }

        return LogisticsDTO.builder()
                .orderId(order.getId())
                .trackingNo(order.getTrackingNo())
                .carrier(carrier)
                .status(status)
                .traces(traces)
                .build();
    }

    private String resolveCarrier(String trackingNo) {
        if (trackingNo.startsWith("SF")) {
            return "顺丰速运";
        }
        if (trackingNo.startsWith("YT")) {
            return "圆通速递";
        }
        if (trackingNo.startsWith("ZTO")) {
            return "中通快递";
        }
        return "默认快递";
    }
}
