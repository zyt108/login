package com.example.ecommerce.config;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Product;
import com.example.ecommerce.domain.User;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
final class DemoOrderSeeder {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    void seedIfEmpty() {
        if (orderRepository.count() > 0) {
            return;
        }
        User user = userRepository.findByEmail("user@example.com").orElse(null);
        if (user == null) {
            return;
        }
        List<Product> products = productRepository.findByDeletedFalse(
                org.springframework.data.domain.PageRequest.of(0, 3)).getContent();
        if (products.size() < 2) {
            return;
        }

        seedOrder(user.getId(), "ORD20260614A001", "PAID", products.get(0), 1, "SF1234567890");
        seedOrder(user.getId(), "ORD20260614B002", "SHIPPED", products.get(1), 2, "YT9876543210");
        if (products.size() > 2) {
            seedOrder(user.getId(), "ORD20260614C003", "PENDING", products.get(2), 1, null);
        }
        log.info("Seeded demo orders for user@example.com");
    }

    private void seedOrder(Long userId, String orderId, String status, Product product,
                           int quantity, String trackingNo) {
        BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(quantity));
        OrderItem item = OrderItem.builder()
                .orderId(orderId)
                .userId(userId)
                .productId(product.getId())
                .productName(product.getName())
                .price(product.getPrice())
                .quantity(quantity)
                .build();

        Order.OrderBuilder builder = Order.builder()
                .id(orderId)
                .userId(userId)
                .status(status)
                .totalAmount(lineTotal)
                .address("北京市朝阳区演示路 88 号")
                .phone("13800138000")
                .remark("课程演示订单")
                .items(new java.util.ArrayList<>(Arrays.asList(item)));

        if (trackingNo != null) {
            builder.trackingNo(trackingNo).shippedAt(LocalDateTime.now().minusDays(1));
        }
        orderRepository.save(builder.build());
    }
}
