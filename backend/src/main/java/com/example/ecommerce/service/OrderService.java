package com.example.ecommerce.service;

import com.example.ecommerce.domain.Coupon;
import com.example.ecommerce.domain.Notification;
import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Product;
import com.example.ecommerce.domain.UserCoupon;
import com.example.ecommerce.dto.request.CreateOrderRequest;
import com.example.ecommerce.dto.request.ShipOrderRequest;
import com.example.ecommerce.dto.response.LogisticsDTO;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.dto.response.OrderItemDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.CouponRepository;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.UserCouponRepository;
import com.example.ecommerce.service.logistics.LogisticsProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final UserCouponRepository userCouponRepository;
    private final CartService cartService;
    private final ProductService productService;
    private final NotificationService notificationService;
    private final LogisticsProvider logisticsProvider;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final String ORDER_STATUS_PENDING = "PENDING";
    private static final String ORDER_STATUS_PAID = "PAID";
    private static final String ORDER_STATUS_SHIPPED = "SHIPPED";
    private static final String ORDER_STATUS_COMPLETED = "COMPLETED";
    private static final String ORDER_STATUS_CANCELLED = "CANCELLED";

    @Transactional
    public OrderDTO createOrder(Long userId, CreateOrderRequest request) {
        List<com.example.ecommerce.dto.response.CartItemDTO> cartItems = cartService.getCart(userId).getItems();
        
        if (cartItems.isEmpty()) {
            throw new BusinessException("购物车为空");
        }

        List<Long> productIds = cartItems.stream()
                .map(com.example.ecommerce.dto.response.CartItemDTO::getProductId)
                .collect(Collectors.toList());

        Map<Long, Product> productMap = productRepository.findByIds(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (com.example.ecommerce.dto.response.CartItemDTO cartItem : cartItems) {
            Product product = productMap.get(cartItem.getProductId());
            if (product == null || product.getStock() < cartItem.getQuantity()) {
                throw new BusinessException("Insufficient stock");
            }
        }

        String orderId = generateOrderId();

        Order order = Order.builder()
                .id(orderId)
                .userId(userId)
                .status(ORDER_STATUS_PENDING)
                .address(request.getAddress())
                .phone(request.getPhone())
                .remark(request.getRemark())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = cartItems.stream()
                .map(cartItem -> {
                    Product product = productMap.get(cartItem.getProductId());
                    return OrderItem.builder()
                            .orderId(orderId)
                            .userId(userId)
                            .productId(product.getId())
                            .productName(product.getName())
                            .price(product.getPrice())
                            .quantity(cartItem.getQuantity())
                            .build();
                })
                .collect(Collectors.toList());

        totalAmount = orderItems.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        totalAmount = applyCoupon(userId, request.getCouponId(), totalAmount);
        order.setTotalAmount(totalAmount);
        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        for (com.example.ecommerce.dto.response.CartItemDTO cartItem : cartItems) {
            productService.decreaseStock(cartItem.getProductId(), cartItem.getQuantity());
        }

        cartService.clearCart(userId);

        notificationService.notifyOrderEvent(savedOrder, Notification.TYPE_ORDER_CREATED,
                "订单创建成功",
                "您的订单 " + orderId + " 已创建，请尽快完成支付。");

        log.info("Order created: orderId={}, userId={}", orderId, userId);
        return toOrderDTO(savedOrder);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getOrders(Long userId, String status, Pageable pageable) {
        Page<Order> orders = isBlank(status)
                ? orderRepository.findByUserId(userId, pageable)
                : orderRepository.findByUserIdAndStatus(userId, status, pageable);
        return orders.map(this::toOrderDTO);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getAdminOrders(String status, Pageable pageable) {
        Page<Order> orders = isBlank(status)
                ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);
        return orders.map(this::toOrderDTO);
    }

    @Transactional(readOnly = true)
    public OrderDTO getAdminOrderById(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return toOrderDTO(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getMerchantOrders(Long merchantId, String status, Pageable pageable) {
        return orderRepository.findByMerchantProducts(merchantId, status, pageable)
                .map(this::toOrderDTO);
    }

    @Transactional(readOnly = true)
    public OrderDTO getMerchantOrderById(Long merchantId, String orderId) {
        if (!orderRepository.existsByMerchantOrder(merchantId, orderId)) {
            throw new BusinessException("无权查看该订单");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return toOrderDTO(order);
    }

    @Transactional
    public OrderDTO shipOrderByMerchant(Long merchantId, String orderId, ShipOrderRequest request) {
        if (!orderRepository.existsByMerchantOrder(merchantId, orderId)) {
            throw new BusinessException("无权操作该订单");
        }
        return shipOrder(orderId, request);
    }

    @Transactional(readOnly = true)
    public LogisticsDTO getMerchantLogistics(Long merchantId, String orderId) {
        if (!orderRepository.existsByMerchantOrder(merchantId, orderId)) {
            throw new BusinessException("无权查看该订单物流");
        }
        return getLogistics(null, orderId, true);
    }

    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long userId, String orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return toOrderDTO(order);
    }

    @Transactional
    public OrderDTO payOrder(Long userId, String orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (ORDER_STATUS_PAID.equals(order.getStatus())) {
            throw new BusinessException("订单已支付");
        }

        if (!ORDER_STATUS_PENDING.equals(order.getStatus())) {
            throw new BusinessException("订单状态不支持支付");
        }

        order.setStatus(ORDER_STATUS_PAID);
        Order updatedOrder = orderRepository.save(order);

        notificationService.notifyOrderEvent(updatedOrder, Notification.TYPE_ORDER_PAID,
                "支付成功",
                "您的订单 " + orderId + " 已支付成功，商家将尽快发货。");

        log.info("Order paid: orderId={}", orderId);
        return toOrderDTO(updatedOrder);
    }

    @Transactional
    public OrderDTO cancelOrder(Long userId, String orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!ORDER_STATUS_PENDING.equals(order.getStatus())) {
            throw new BusinessException("仅待支付订单可取消");
        }

        for (OrderItem item : order.getItems()) {
            productService.increaseStock(item.getProductId(), item.getQuantity());
        }

        order.setStatus(ORDER_STATUS_CANCELLED);
        Order updatedOrder = orderRepository.save(order);

        notificationService.notifyOrderEvent(updatedOrder, Notification.TYPE_ORDER_CANCELLED,
                "订单已取消",
                "您的订单 " + orderId + " 已取消。");

        log.info("Order cancelled: orderId={}, userId={}", orderId, userId);
        return toOrderDTO(updatedOrder);
    }

    @Transactional
    public OrderDTO shipOrder(String orderId, ShipOrderRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!ORDER_STATUS_PAID.equals(order.getStatus())) {
            throw new BusinessException("仅已支付订单可发货");
        }

        order.setStatus(ORDER_STATUS_SHIPPED);
        order.setTrackingNo(request.getTrackingNo());
        order.setShippedAt(LocalDateTime.now());
        Order updatedOrder = orderRepository.save(order);

        notificationService.notifyOrderEvent(updatedOrder, Notification.TYPE_ORDER_SHIPPED,
                "订单已发货",
                "您的订单 " + orderId + " 已发货，物流单号 " + request.getTrackingNo() + "。");

        log.info("Order shipped: orderId={}, trackingNo={}", orderId, request.getTrackingNo());
        return toOrderDTO(updatedOrder);
    }

    @Transactional
    public OrderDTO confirmOrder(Long userId, String orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!ORDER_STATUS_SHIPPED.equals(order.getStatus())) {
            throw new BusinessException("仅已发货订单可确认收货");
        }

        order.setStatus(ORDER_STATUS_COMPLETED);
        Order updatedOrder = orderRepository.save(order);

        notificationService.notifyOrderEvent(updatedOrder, Notification.TYPE_ORDER_COMPLETED,
                "订单已完成",
                "您的订单 " + orderId + " 已确认收货，感谢您的购买。");

        log.info("Order completed: orderId={}, userId={}", orderId, userId);
        return toOrderDTO(updatedOrder);
    }

    @Transactional(readOnly = true)
    public LogisticsDTO getLogistics(Long userId, String orderId, boolean adminAccess) {
        Order order = adminAccess
                ? orderRepository.findById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Order", orderId))
                : orderRepository.findByIdAndUserId(orderId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (order.getTrackingNo() == null || order.getTrackingNo().isEmpty()) {
            throw new BusinessException("订单暂无物流信息");
        }
        if (!ORDER_STATUS_SHIPPED.equals(order.getStatus()) && !ORDER_STATUS_COMPLETED.equals(order.getStatus())) {
            throw new BusinessException("订单尚未发货");
        }

        return logisticsProvider.query(order);
    }

    private BigDecimal applyCoupon(Long userId, Long couponId, BigDecimal totalAmount) {
        if (couponId == null) {
            return totalAmount;
        }

        UserCoupon userCoupon = userCouponRepository
                .findByUserIdAndCouponIdAndStatus(userId, couponId, UserCoupon.STATUS_CLAIMED)
                .orElseThrow(() -> new BusinessException("请先领取优惠券"));

        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", couponId));

        LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(coupon.getEnabled())) {
            throw new BusinessException("优惠券不可用");
        }
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            throw new BusinessException("优惠券不在有效期内");
        }
        if (coupon.getMinAmount() != null && totalAmount.compareTo(coupon.getMinAmount()) < 0) {
            throw new BusinessException("未达到优惠券使用门槛");
        }

        BigDecimal discount;
        if ("PERCENT".equalsIgnoreCase(coupon.getDiscountType())) {
            discount = totalAmount.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue();
        }

        if (discount.compareTo(totalAmount) > 0) {
            discount = totalAmount;
        }

        userCoupon.setStatus(UserCoupon.STATUS_USED);
        userCoupon.setUsedAt(LocalDateTime.now());
        userCouponRepository.save(userCoupon);

        coupon.setUsedQuantity(coupon.getUsedQuantity() + 1);
        couponRepository.save(coupon);

        return totalAmount.subtract(discount).max(BigDecimal.ZERO);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String generateOrderId() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uuid = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "ORD" + timestamp + uuid;
    }

    private OrderDTO toOrderDTO(Order order) {
        List<OrderItemDTO> items = order.getItems().stream()
                .map(item -> OrderItemDTO.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .build())
                .collect(Collectors.toList());

        return OrderDTO.builder()
                .id(order.getId())
                .userId(order.getUserId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .address(order.getAddress())
                .phone(order.getPhone())
                .remark(order.getRemark())
                .trackingNo(order.getTrackingNo())
                .shippedAt(order.getShippedAt() != null ? order.getShippedAt().format(FORMATTER) : null)
                .items(items)
                .createdAt(order.getCreatedAt().format(FORMATTER))
                .build();
    }
}