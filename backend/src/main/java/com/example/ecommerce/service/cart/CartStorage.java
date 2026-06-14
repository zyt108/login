package com.example.ecommerce.service.cart;

import java.util.List;
import java.util.Optional;

public interface CartStorage {

    List<CartEntry> findByUserId(Long userId);

    Optional<CartEntry> findByEntryId(Long userId, Long entryId);

    void saveOrUpdate(Long userId, Long productId, int quantity);

    void updateQuantityByEntryId(Long userId, Long entryId, int quantity);

    void removeByEntryId(Long userId, Long entryId);

    void clear(Long userId);
}
