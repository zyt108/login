package com.example.ecommerce.service;

import com.example.ecommerce.domain.AfterSale;
import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.request.CreateAfterSaleRequest;
import com.example.ecommerce.dto.response.AfterSaleDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.AfterSaleRepository;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AfterSaleServiceTest {

    @Mock
    private AfterSaleRepository afterSaleRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    private AfterSaleService afterSaleService;

    @BeforeEach
    void setUp() {
        afterSaleService = new AfterSaleService(
                afterSaleRepository, orderItemRepository, orderRepository, productRepository,
                new RefundService(), new ObjectMapper());
    }

    @Test
    void getUserAfterSales_shouldReturnPage() {
        AfterSale afterSale = buildAfterSale(1L);
        when(afterSaleRepository.findByUserId(1L, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(afterSale)));

        Page<AfterSaleDTO> result = afterSaleService.getUserAfterSales(1L, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getAfterSalesByStatus_shouldFilterByStatus() {
        AfterSale afterSale = buildAfterSale(1L);
        when(afterSaleRepository.findByStatus("PENDING", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(afterSale)));

        Page<AfterSaleDTO> result = afterSaleService.getAfterSalesByStatus("PENDING", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getAfterSale_shouldThrow_whenNotFound() {
        when(afterSaleRepository.findByIdAndUserId(1L, 10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> afterSaleService.getAfterSale(10L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createAfterSale_shouldThrow_whenOrderStatusInvalid() {
        OrderItem orderItem = OrderItem.builder()
                .id(1L).orderId("ORD001").productId(1L)
                .price(new BigDecimal("100.00")).quantity(1).build();
        Order order = Order.builder().id("ORD001").userId(1L).status("PENDING").build();
        when(orderItemRepository.findById(1L)).thenReturn(Optional.of(orderItem));
        when(orderRepository.findById("ORD001")).thenReturn(Optional.of(order));

        CreateAfterSaleRequest request = new CreateAfterSaleRequest(1L, "REFUND", "质量问题", null);

        assertThatThrownBy(() -> afterSaleService.createAfterSale(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Order status does not support after sale");
    }

    @Test
    void createAfterSale_shouldSaveAfterSale() {
        OrderItem orderItem = OrderItem.builder()
                .id(1L).orderId("ORD001").productId(1L)
                .price(new BigDecimal("100.00")).quantity(2).build();
        Order order = Order.builder().id("ORD001").userId(1L).status("PAID").build();
        when(orderItemRepository.findById(1L)).thenReturn(Optional.of(orderItem));
        when(orderRepository.findById("ORD001")).thenReturn(Optional.of(order));
        when(afterSaleRepository.save(any(AfterSale.class))).thenAnswer(invocation -> {
            AfterSale afterSale = invocation.getArgument(0);
            afterSale.setId(5L);
            afterSale.setCreatedAt(LocalDateTime.now());
            return afterSale;
        });

        CreateAfterSaleRequest request = new CreateAfterSaleRequest(1L, "REFUND", "质量问题", null);
        AfterSaleDTO result = afterSaleService.createAfterSale(1L, request);

        assertThat(result.getStatus()).isEqualTo("PENDING");
        assertThat(result.getRefundAmount()).isEqualByComparingTo("200.00");
    }

    @Test
    void processAfterSale_shouldUpdateStatus() {
        AfterSale afterSale = buildAfterSale(5L);
        when(afterSaleRepository.findById(5L)).thenReturn(Optional.of(afterSale));
        when(afterSaleRepository.save(afterSale)).thenReturn(afterSale);

        AfterSaleDTO result = afterSaleService.processAfterSale(5L, "APPROVED", "同意退款");

        assertThat(result.getStatus()).isEqualTo("REFUNDED");
        assertThat(result.getReply()).isEqualTo("同意退款");
        verify(afterSaleRepository).save(afterSale);
    }

    @Test
    void createAfterSale_shouldThrow_whenUnauthorized() {
        OrderItem orderItem = OrderItem.builder()
                .id(1L).orderId("ORD001").productId(1L)
                .price(new BigDecimal("100.00")).quantity(1).build();
        Order order = Order.builder().id("ORD001").userId(2L).status("PAID").build();
        when(orderItemRepository.findById(1L)).thenReturn(Optional.of(orderItem));
        when(orderRepository.findById("ORD001")).thenReturn(Optional.of(order));

        CreateAfterSaleRequest request = new CreateAfterSaleRequest(1L, "REFUND", "质量问题", null);

        assertThatThrownBy(() -> afterSaleService.createAfterSale(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Unauthorized to create after sale");
    }

    @Test
    void processAfterSaleByMerchant_shouldUpdate_whenOwner() {
        AfterSale afterSale = buildAfterSale(5L);
        Product product = Product.builder().id(1L).merchantId(9L).deleted(false).build();
        when(afterSaleRepository.findById(5L)).thenReturn(Optional.of(afterSale));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(afterSaleRepository.save(afterSale)).thenReturn(afterSale);

        AfterSaleDTO result = afterSaleService.processAfterSaleByMerchant(9L, 5L, "APPROVED", "同意");

        assertThat(result.getStatus()).isEqualTo("REFUNDED");
    }

    @Test
    void processAfterSaleByMerchant_shouldThrow_whenNotOwner() {
        AfterSale afterSale = buildAfterSale(5L);
        Product product = Product.builder().id(1L).merchantId(99L).deleted(false).build();
        when(afterSaleRepository.findById(5L)).thenReturn(Optional.of(afterSale));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> afterSaleService.processAfterSaleByMerchant(9L, 5L, "APPROVED", "同意"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("无权处理该售后");
    }

    private AfterSale buildAfterSale(Long id) {
        return AfterSale.builder()
                .id(id)
                .orderId("ORD001")
                .orderItemId(1L)
                .productId(1L)
                .userId(1L)
                .type("REFUND")
                .reason("测试")
                .refundAmount(new BigDecimal("100.00"))
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();
    }
}
