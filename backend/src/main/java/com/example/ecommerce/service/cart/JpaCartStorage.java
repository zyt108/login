package com.example.ecommerce.service.cart;

import com.example.ecommerce.domain.CartItem;
import com.example.ecommerce.repository.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "cart.storage", havingValue = "jpa", matchIfMissing = true)
@RequiredArgsConstructor
public class JpaCartStorage implements CartStorage {

    private final CartItemRepository cartItemRepository;

    @Override
    public List<CartEntry> findByUserId(Long userId) {
        return cartItemRepository.findByUserId(userId).stream()
                .map(this::toEntry)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<CartEntry> findByEntryId(Long userId, Long entryId) {
        return cartItemRepository.findById(entryId)
                .filter(item -> userId.equals(item.getUserId()))
                .map(this::toEntry);
    }

    @Override
    public void saveOrUpdate(Long userId, Long productId, int quantity) {
        CartItem existing = cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElse(null);
        if (existing != null) {
            existing.setQuantity(quantity);
            cartItemRepository.save(existing);
            return;
        }
        cartItemRepository.save(CartItem.builder()
                .userId(userId)
                .productId(productId)
                .quantity(quantity)
                .build());
    }

    @Override
    public void updateQuantityByEntryId(Long userId, Long entryId, int quantity) {
        CartItem cartItem = cartItemRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        if (!userId.equals(cartItem.getUserId())) {
            throw new IllegalArgumentException("Unauthorized cart item");
        }
        cartItem.setQuantity(quantity);
        cartItemRepository.save(cartItem);
    }

    @Override
    public void removeByEntryId(Long userId, Long entryId) {
        CartItem cartItem = cartItemRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        if (!userId.equals(cartItem.getUserId())) {
            throw new IllegalArgumentException("Unauthorized cart item");
        }
        cartItemRepository.delete(cartItem);
    }

    @Override
    public void clear(Long userId) {
        cartItemRepository.deleteByUserId(userId);
    }

    private CartEntry toEntry(CartItem item) {
        return CartEntry.builder()
                .entryId(item.getId())
                .productId(item.getProductId())
                .quantity(item.getQuantity())
                .build();
    }
}
