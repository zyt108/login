package com.example.ecommerce.service.cart;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "cart.storage", havingValue = "redis")
@RequiredArgsConstructor
public class RedisCartStorage implements CartStorage {

    private static final String KEY_PREFIX = "cart:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public List<CartEntry> findByUserId(Long userId) {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(cartKey(userId));
        List<CartEntry> result = new ArrayList<>();
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            Long productId = Long.parseLong(entry.getKey().toString());
            int quantity = Integer.parseInt(entry.getValue().toString());
            result.add(CartEntry.builder()
                    .entryId(productId)
                    .productId(productId)
                    .quantity(quantity)
                    .build());
        }
        return result;
    }

    @Override
    public Optional<CartEntry> findByEntryId(Long userId, Long entryId) {
        Object value = redisTemplate.opsForHash().get(cartKey(userId), String.valueOf(entryId));
        if (value == null) {
            return Optional.empty();
        }
        return Optional.of(CartEntry.builder()
                .entryId(entryId)
                .productId(entryId)
                .quantity(Integer.parseInt(value.toString()))
                .build());
    }

    @Override
    public void saveOrUpdate(Long userId, Long productId, int quantity) {
        String key = cartKey(userId);
        redisTemplate.opsForHash().put(key, String.valueOf(productId), String.valueOf(quantity));
        redisTemplate.expire(key, 30, TimeUnit.DAYS);
    }

    @Override
    public void updateQuantityByEntryId(Long userId, Long entryId, int quantity) {
        saveOrUpdate(userId, entryId, quantity);
    }

    @Override
    public void removeByEntryId(Long userId, Long entryId) {
        redisTemplate.opsForHash().delete(cartKey(userId), String.valueOf(entryId));
    }

    @Override
    public void clear(Long userId) {
        redisTemplate.delete(cartKey(userId));
    }

    private String cartKey(Long userId) {
        return KEY_PREFIX + userId;
    }
}
