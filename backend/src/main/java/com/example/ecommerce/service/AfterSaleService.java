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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AfterSaleService {

    private final AfterSaleRepository afterSaleRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final RefundService refundService;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    public Page<AfterSaleDTO> getUserAfterSales(Long userId, Pageable pageable) {
        return afterSaleRepository.findByUserId(userId, pageable)
                .map(this::toAfterSaleDTO);
    }

    public Page<AfterSaleDTO> getAfterSalesByStatus(String status, Pageable pageable) {
        Page<AfterSale> afterSales = status == null || status.isEmpty()
                ? afterSaleRepository.findAll(pageable)
                : afterSaleRepository.findByStatus(status, pageable);
        return afterSales.map(this::toAfterSaleDTO);
    }

    public Page<AfterSaleDTO> getMerchantAfterSales(Long merchantId, String status, Pageable pageable) {
        return afterSaleRepository.findByMerchantId(merchantId, status, pageable)
                .map(this::toAfterSaleDTO);
    }

    public AfterSaleDTO getAfterSale(Long userId, Long id) {
        AfterSale afterSale = afterSaleRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("AfterSale", id));
        return toAfterSaleDTO(afterSale);
    }

    @Transactional
    public AfterSaleDTO createAfterSale(Long userId, CreateAfterSaleRequest request) {
        OrderItem orderItem = orderItemRepository.findById(request.getOrderItemId())
                .orElseThrow(() -> new ResourceNotFoundException("OrderItem", request.getOrderItemId()));

        Order order = orderRepository.findById(orderItem.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderItem.getOrderId()));

        if (!userId.equals(order.getUserId())) {
            throw new BusinessException("Unauthorized to create after sale");
        }

        if (!"PAID".equals(order.getStatus()) && !"SHIPPED".equals(order.getStatus())) {
            throw new BusinessException("Order status does not support after sale");
        }

        BigDecimal refundAmount = orderItem.getPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity()));

        AfterSale afterSale = AfterSale.builder()
                .orderId(orderItem.getOrderId())
                .orderItemId(request.getOrderItemId())
                .userId(userId)
                .productId(orderItem.getProductId())
                .type(request.getType())
                .reason(request.getReason())
                .images(toJson(request.getImages()))
                .refundAmount(refundAmount)
                .status("PENDING")
                .build();

        AfterSale saved = afterSaleRepository.save(afterSale);
        log.info("AfterSale created: userId={}, afterSaleId={}", userId, saved.getId());
        return toAfterSaleDTO(saved);
    }

    @Transactional
    public AfterSaleDTO processAfterSale(Long id, String status, String reply) {
        AfterSale afterSale = afterSaleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AfterSale", id));

        return applyAfterSaleDecision(afterSale, status, reply, "admin");
    }

    @Transactional
    public AfterSaleDTO processAfterSaleByMerchant(Long merchantId, Long id, String status, String reply) {
        AfterSale afterSale = afterSaleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AfterSale", id));
        Product product = productRepository.findById(afterSale.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", afterSale.getProductId()));
        if (!merchantId.equals(product.getMerchantId())) {
            throw new BusinessException("无权处理该售后");
        }
        if (!"PENDING".equals(afterSale.getStatus())) {
            throw new BusinessException("售后已处理");
        }

        return applyAfterSaleDecision(afterSale, status, reply,
                "merchant:" + merchantId);
    }

    private AfterSaleDTO applyAfterSaleDecision(AfterSale afterSale, String status, String reply, String actor) {
        afterSale.setReply(reply);
        if ("APPROVED".equals(status) && isRefundType(afterSale.getType())) {
            refundService.processRefund(afterSale);
            afterSale.setStatus("REFUNDED");
        } else {
            afterSale.setStatus(status);
        }
        AfterSale updated = afterSaleRepository.save(afterSale);
        log.info("AfterSale processed by {}: id={}, status={}", actor, afterSale.getId(), updated.getStatus());
        return toAfterSaleDTO(updated);
    }

    private boolean isRefundType(String type) {
        return "REFUND".equals(type) || "RETURN".equals(type);
    }

    private AfterSaleDTO toAfterSaleDTO(AfterSale afterSale) {
        return AfterSaleDTO.builder()
                .id(afterSale.getId())
                .orderId(afterSale.getOrderId())
                .orderItemId(afterSale.getOrderItemId())
                .productId(afterSale.getProductId())
                .type(afterSale.getType())
                .reason(afterSale.getReason())
                .images(fromJson(afterSale.getImages()))
                .refundAmount(afterSale.getRefundAmount())
                .status(afterSale.getStatus())
                .reply(afterSale.getReply())
                .createdAt(afterSale.getCreatedAt().format(FORMATTER))
                .build();
    }

    private String toJson(List<String> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            log.error("JSON serialization failed", e);
            return null;
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            log.error("JSON deserialization failed", e);
            return Collections.emptyList();
        }
    }
}
