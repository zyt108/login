package com.example.ecommerce.service;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderExportService {

    private static final byte[] UTF8_BOM = new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final String HEADER =
            "订单号,用户ID,状态,金额,收货地址,手机号,物流单号,商品摘要,下单时间\n";

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public byte[] exportAdminOrders(String status) {
        List<Order> orders = isBlank(status)
                ? orderRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                : orderRepository.findByStatusOrderByCreatedAtDesc(status);
        return buildCsv(orders);
    }

    @Transactional(readOnly = true)
    public byte[] exportMerchantOrders(Long merchantId, String status) {
        List<Order> orders = orderRepository.findAllByMerchantProducts(merchantId, status);
        return buildCsv(orders);
    }

    private byte[] buildCsv(List<Order> orders) {
        StringBuilder builder = new StringBuilder();
        builder.append(HEADER);
        for (Order order : orders) {
            builder.append(csv(order.getId())).append(',')
                    .append(csv(String.valueOf(order.getUserId()))).append(',')
                    .append(csv(order.getStatus())).append(',')
                    .append(csv(order.getTotalAmount().toPlainString())).append(',')
                    .append(csv(order.getAddress())).append(',')
                    .append(csv(order.getPhone())).append(',')
                    .append(csv(nullToEmpty(order.getTrackingNo()))).append(',')
                    .append(csv(summarizeItems(order.getItems()))).append(',')
                    .append(csv(order.getCreatedAt().toString()))
                    .append('\n');
        }
        byte[] content = builder.toString().getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[UTF8_BOM.length + content.length];
        System.arraycopy(UTF8_BOM, 0, result, 0, UTF8_BOM.length);
        System.arraycopy(content, 0, result, UTF8_BOM.length, content.length);
        return result;
    }

    private String summarizeItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        return items.stream()
                .map(item -> item.getProductName() + "x" + item.getQuantity())
                .collect(Collectors.joining("; "));
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
