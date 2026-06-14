package com.example.ecommerce.service;

import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.request.AddCartItemRequest;
import com.example.ecommerce.dto.request.UpdateCartItemRequest;
import com.example.ecommerce.dto.response.CartDTO;
import com.example.ecommerce.dto.response.CartItemDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.service.cart.CartEntry;
import com.example.ecommerce.service.cart.CartStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartStorage cartStorage;
    private final ProductRepository productRepository;

    public CartDTO getCart(Long userId) {
        List<CartEntry> entries = cartStorage.findByUserId(userId);
        return buildCartDTO(userId, entries);
    }

    @Transactional
    public CartDTO addItem(Long userId, AddCartItemRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.getProductId()));

        if (product.getDeleted() || product.getStock() < request.getQuantity()) {
            throw new BusinessException("商品库存不足");
        }

        int existingQty = cartStorage.findByUserId(userId).stream()
                .filter(entry -> request.getProductId().equals(entry.getProductId()))
                .map(CartEntry::getQuantity)
                .findFirst()
                .orElse(0);
        int newQuantity = existingQty + request.getQuantity();
        if (product.getStock() < newQuantity) {
            throw new BusinessException("商品库存不足");
        }

        cartStorage.saveOrUpdate(userId, request.getProductId(), newQuantity);
        log.info("Cart item added: userId={}, productId={}", userId, request.getProductId());
        return getCart(userId);
    }

    @Transactional
    public CartDTO updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        CartEntry entry = cartStorage.findByEntryId(userId, itemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", itemId));

        Product product = productRepository.findById(entry.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", entry.getProductId()));
        if (product.getDeleted() || product.getStock() < request.getQuantity()) {
            throw new BusinessException("商品库存不足");
        }

        cartStorage.updateQuantityByEntryId(userId, itemId, request.getQuantity());
        log.info("Cart item updated: userId={}, itemId={}", userId, itemId);
        return getCart(userId);
    }

    @Transactional
    public CartDTO removeItem(Long userId, Long itemId) {
        if (!cartStorage.findByEntryId(userId, itemId).isPresent()) {
            throw new ResourceNotFoundException("CartItem", itemId);
        }
        cartStorage.removeByEntryId(userId, itemId);
        log.info("Cart item removed: userId={}, itemId={}", userId, itemId);
        return getCart(userId);
    }

    @Transactional
    public void clearCart(Long userId) {
        cartStorage.clear(userId);
        log.info("Cart cleared: userId={}", userId);
    }

    private CartDTO buildCartDTO(Long userId, List<CartEntry> entries) {
        List<Long> productIds = entries.stream()
                .map(CartEntry::getProductId)
                .collect(Collectors.toList());

        Map<Long, Product> productMap = productRepository.findByIds(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartItemDTO> items = entries.stream()
                .map(entry -> {
                    Product product = productMap.get(entry.getProductId());
                    if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
                        return null;
                    }
                    return CartItemDTO.builder()
                            .id(entry.getEntryId())
                            .productId(entry.getProductId())
                            .productName(product.getName())
                            .price(product.getPrice())
                            .quantity(entry.getQuantity())
                            .subtotal(product.getPrice().multiply(BigDecimal.valueOf(entry.getQuantity())))
                            .build();
                })
                .filter(item -> item != null)
                .collect(Collectors.toList());

        BigDecimal totalPrice = items.stream()
                .map(CartItemDTO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Integer totalCount = items.stream()
                .map(CartItemDTO::getQuantity)
                .reduce(0, Integer::sum);

        return CartDTO.builder()
                .userId(userId)
                .items(items)
                .totalPrice(totalPrice)
                .totalCount(totalCount)
                .build();
    }
}
