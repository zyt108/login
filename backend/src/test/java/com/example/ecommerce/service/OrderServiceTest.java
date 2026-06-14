package com.example.ecommerce.service;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.request.CreateOrderRequest;
import com.example.ecommerce.dto.request.ShipOrderRequest;
import com.example.ecommerce.dto.response.CartDTO;
import com.example.ecommerce.dto.response.CartItemDTO;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private com.example.ecommerce.repository.CouponRepository couponRepository;

    @Mock
    private com.example.ecommerce.repository.UserCouponRepository userCouponRepository;

    @Mock
    private CartService cartService;

    @Mock
    private ProductService productService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private com.example.ecommerce.service.logistics.LogisticsProvider logisticsProvider;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createOrder_shouldThrow_whenCartEmpty() {
        when(cartService.getCart(1L)).thenReturn(CartDTO.builder()
                .userId(1L)
                .items(Collections.emptyList())
                .build());

        CreateOrderRequest request = new CreateOrderRequest("北京市朝阳区", "13800138000", "尽快发货", null);

        assertThatThrownBy(() -> orderService.createOrder(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("购物车为空");
    }

    @Test
    void createOrder_shouldCreateOrder_whenCartHasItems() {
        CartItemDTO cartItem = CartItemDTO.builder()
                .productId(1L)
                .productName("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .quantity(2)
                .subtotal(new BigDecimal("598.00"))
                .build();

        when(cartService.getCart(1L)).thenReturn(CartDTO.builder()
                .userId(1L)
                .items(Collections.singletonList(cartItem))
                .build());

        Product product = Product.builder()
                .id(1L)
                .name("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .stock(10)
                .build();

        when(productRepository.findByIds(Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(product));

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setCreatedAt(LocalDateTime.now());
            return order;
        });

        CreateOrderRequest request = new CreateOrderRequest("北京市朝阳区", "13800138000", "尽快发货", null);
        OrderDTO result = orderService.createOrder(1L, request);

        assertThat(result.getStatus()).isEqualTo("PENDING");
        assertThat(result.getTotalAmount()).isEqualByComparingTo("598.00");
        assertThat(result.getItems()).hasSize(1);
        verify(productService).decreaseStock(1L, 2);
        verify(cartService).clearCart(1L);
    }

    @Test
    void payOrder_shouldUpdateStatus_whenOrderPending() {
        Order order = Order.builder()
                .id("ORD202606110001")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("598.00"))
                .address("北京市朝阳区")
                .phone("13800138000")
                .items(Arrays.asList(OrderItem.builder()
                        .productId(1L)
                        .productName("蓝牙耳机")
                        .price(new BigDecimal("299.00"))
                        .quantity(2)
                        .build()))
                .createdAt(LocalDateTime.now())
                .build();

        when(orderRepository.findByIdAndUserId("ORD202606110001", 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderDTO result = orderService.payOrder(1L, "ORD202606110001");

        assertThat(result.getStatus()).isEqualTo("PAID");
        verify(orderRepository).save(order);
    }

    @Test
    void payOrder_shouldThrow_whenAlreadyPaid() {
        Order order = Order.builder()
                .id("ORD202606110001")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("598.00"))
                .address("北京市朝阳区")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();

        when(orderRepository.findByIdAndUserId("ORD202606110001", 1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.payOrder(1L, "ORD202606110001"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单已支付");
    }

    @Test
    void cancelOrder_shouldRestoreStock_whenOrderPending() {
        OrderItem item = OrderItem.builder()
                .productId(1L)
                .productName("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .quantity(2)
                .build();
        Order order = Order.builder()
                .id("ORD202606110002")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("598.00"))
                .address("北京市朝阳区")
                .phone("13800138000")
                .items(Collections.singletonList(item))
                .createdAt(LocalDateTime.now())
                .build();

        when(orderRepository.findByIdAndUserId("ORD202606110002", 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderDTO result = orderService.cancelOrder(1L, "ORD202606110002");

        assertThat(result.getStatus()).isEqualTo("CANCELLED");
        verify(productService).increaseStock(1L, 2);
    }

    @Test
    void confirmOrder_shouldUpdateStatus_whenOrderShipped() {
        Order order = Order.builder()
                .id("ORD202606110003")
                .userId(1L)
                .status("SHIPPED")
                .totalAmount(new BigDecimal("598.00"))
                .address("北京市朝阳区")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();

        when(orderRepository.findByIdAndUserId("ORD202606110003", 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderDTO result = orderService.confirmOrder(1L, "ORD202606110003");

        assertThat(result.getStatus()).isEqualTo("COMPLETED");
        verify(orderRepository).save(order);
    }

    @Test
    void getAdminOrders_shouldReturnAllOrders() {
        Order order = Order.builder()
                .id("ORD202606110004")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findAll(PageRequest.of(0, 10)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.singletonList(order)));

        org.springframework.data.domain.Page<OrderDTO> result =
                orderService.getAdminOrders(null, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void shipOrder_shouldUpdateStatus_whenOrderPaid() {
        Order order = Order.builder()
                .id("ORD202606110005")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findById("ORD202606110005")).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderDTO result = orderService.shipOrder("ORD202606110005", new ShipOrderRequest("SF1234567890"));

        assertThat(result.getStatus()).isEqualTo("SHIPPED");
        assertThat(result.getTrackingNo()).isEqualTo("SF1234567890");
    }

    @Test
    void getMerchantOrders_shouldReturnPage() {
        Order order = Order.builder()
                .id("ORD202606110006")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByMerchantProducts(eq(9L), eq(null), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.singletonList(order)));

        org.springframework.data.domain.Page<OrderDTO> result =
                orderService.getMerchantOrders(9L, null, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getOrderById_shouldReturnOrder() {
        Order order = Order.builder()
                .id("ORD202606110007")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByIdAndUserId("ORD202606110007", 1L)).thenReturn(Optional.of(order));

        OrderDTO result = orderService.getOrderById(1L, "ORD202606110007");

        assertThat(result.getId()).isEqualTo("ORD202606110007");
    }

    @Test
    void getAdminOrderById_shouldReturnOrder() {
        Order order = Order.builder()
                .id("ORD202606110008")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findById("ORD202606110008")).thenReturn(Optional.of(order));

        OrderDTO result = orderService.getAdminOrderById("ORD202606110008");

        assertThat(result.getStatus()).isEqualTo("PAID");
    }

    @Test
    void payOrder_shouldThrow_whenStatusInvalid() {
        Order order = Order.builder()
                .id("ORD202606110009")
                .userId(1L)
                .status("CANCELLED")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByIdAndUserId("ORD202606110009", 1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.payOrder(1L, "ORD202606110009"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单状态不支持支付");
    }

    @Test
    void getOrders_shouldReturnUserOrders() {
        Order order = Order.builder()
                .id("ORD202606110010")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByUserId(1L, PageRequest.of(0, 10)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.singletonList(order)));

        assertThat(orderService.getOrders(1L, null, PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    @Test
    void getAdminOrders_shouldFilterByStatus() {
        Order order = Order.builder()
                .id("ORD202606110011")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByStatus("PAID", PageRequest.of(0, 10)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.singletonList(order)));

        assertThat(orderService.getAdminOrders("PAID", PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    @Test
    void cancelOrder_shouldThrow_whenNotPending() {
        Order order = Order.builder()
                .id("ORD202606110012")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByIdAndUserId("ORD202606110012", 1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder(1L, "ORD202606110012"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("仅待支付订单可取消");
    }

    @Test
    void confirmOrder_shouldThrow_whenNotShipped() {
        Order order = Order.builder()
                .id("ORD202606110013")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByIdAndUserId("ORD202606110013", 1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.confirmOrder(1L, "ORD202606110013"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("仅已发货订单可确认收货");
    }

    @Test
    void shipOrder_shouldThrow_whenNotPaid() {
        Order order = Order.builder()
                .id("ORD202606110014")
                .userId(1L)
                .status("PENDING")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .build();
        when(orderRepository.findById("ORD202606110014")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.shipOrder("ORD202606110014", new ShipOrderRequest("SF000")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("仅已支付订单可发货");
    }

    @Test
    void createOrder_shouldThrow_whenInsufficientStock() {
        CartItemDTO cartItem = CartItemDTO.builder()
                .productId(1L)
                .productName("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .quantity(10)
                .subtotal(new BigDecimal("2990.00"))
                .build();
        when(cartService.getCart(1L)).thenReturn(CartDTO.builder()
                .userId(1L)
                .items(Collections.singletonList(cartItem))
                .build());
        Product product = Product.builder()
                .id(1L)
                .name("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .stock(2)
                .build();
        when(productRepository.findByIds(Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(product));

        CreateOrderRequest request = new CreateOrderRequest("北京市", "13800138000", null, null);

        assertThatThrownBy(() -> orderService.createOrder(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Insufficient stock");
    }

    @Test
    void getLogistics_shouldReturnTraces_whenShipped() {
        Order order = Order.builder()
                .id("ORD202606110015")
                .userId(1L)
                .status("SHIPPED")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .trackingNo("SF1234567890")
                .shippedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .items(Collections.emptyList())
                .build();
        when(orderRepository.findByIdAndUserId("ORD202606110015", 1L)).thenReturn(Optional.of(order));
        when(logisticsProvider.query(order)).thenReturn(
                com.example.ecommerce.dto.response.LogisticsDTO.builder()
                        .orderId("ORD202606110015")
                        .trackingNo("SF1234567890")
                        .carrier("顺丰速运")
                        .status("运输中")
                        .traces(Collections.singletonList(
                                com.example.ecommerce.dto.response.LogisticsTraceDTO.builder()
                                        .time("2026-06-11T10:00:00Z")
                                        .location("分拨中心")
                                        .description("运输中")
                                        .build()))
                        .build());

        com.example.ecommerce.dto.response.LogisticsDTO logistics =
                orderService.getLogistics(1L, "ORD202606110015", false);

        assertThat(logistics.getTrackingNo()).isEqualTo("SF1234567890");
        assertThat(logistics.getCarrier()).isEqualTo("顺丰速运");
        assertThat(logistics.getTraces()).isNotEmpty();
    }

    @Test
    void getLogistics_shouldReturnSignedStatus_whenCompleted() {
        Order order = Order.builder()
                .id("ORD202606110016")
                .userId(1L)
                .status("COMPLETED")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .trackingNo("YT1234567890")
                .shippedAt(LocalDateTime.now().minusDays(2))
                .createdAt(LocalDateTime.now().minusDays(3))
                .updatedAt(LocalDateTime.now())
                .items(Collections.emptyList())
                .build();
        when(orderRepository.findById("ORD202606110016")).thenReturn(Optional.of(order));
        when(logisticsProvider.query(order)).thenReturn(
                com.example.ecommerce.dto.response.LogisticsDTO.builder()
                        .orderId("ORD202606110016")
                        .trackingNo("YT1234567890")
                        .carrier("默认快递")
                        .status("已签收")
                        .traces(Arrays.asList(
                                com.example.ecommerce.dto.response.LogisticsTraceDTO.builder().build(),
                                com.example.ecommerce.dto.response.LogisticsTraceDTO.builder().build(),
                                com.example.ecommerce.dto.response.LogisticsTraceDTO.builder().build()))
                        .build());

        com.example.ecommerce.dto.response.LogisticsDTO logistics =
                orderService.getLogistics(null, "ORD202606110016", true);

        assertThat(logistics.getStatus()).isEqualTo("已签收");
        assertThat(logistics.getCarrier()).isEqualTo("默认快递");
        assertThat(logistics.getTraces()).hasSize(3);
    }

    @Test
    void shipOrderByMerchant_shouldShip_whenMerchantOwnsOrder() {
        Order order = Order.builder()
                .id("ORD-M1")
                .userId(1L)
                .status("PAID")
                .totalAmount(new BigDecimal("100"))
                .address("地址")
                .phone("138")
                .items(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        when(orderRepository.existsByMerchantOrder(9L, "ORD-M1")).thenReturn(true);
        when(orderRepository.findById("ORD-M1")).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderDTO result = orderService.shipOrderByMerchant(9L, "ORD-M1",
                new ShipOrderRequest("SF999"));

        assertThat(result.getStatus()).isEqualTo("SHIPPED");
        assertThat(order.getTrackingNo()).isEqualTo("SF999");
    }

    @Test
    void getLogistics_shouldThrow_whenNoTrackingNo() {
        Order order = Order.builder()
                .id("ORD202606110017")
                .userId(1L)
                .status("SHIPPED")
                .totalAmount(new BigDecimal("100.00"))
                .address("地址")
                .phone("13800138000")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .items(Collections.emptyList())
                .build();
        when(orderRepository.findByIdAndUserId("ORD202606110017", 1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.getLogistics(1L, "ORD202606110017", false))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单暂无物流信息");
    }
}
