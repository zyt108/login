package com.example.ecommerce.service.cache;

import com.example.ecommerce.dto.response.ProductDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@ConditionalOnProperty(name = "cache.product.enabled", havingValue = "true")
@RequiredArgsConstructor
public class ProductCacheService {

    private static final String KEY_PREFIX = "product:detail:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${cache.product.ttl-seconds:300}")
    private long ttlSeconds;

    public Optional<ProductDTO> get(Long productId) {
        String json = redisTemplate.opsForValue().get(key(productId));
        if (json == null || json.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, ProductDTO.class));
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize product cache: id={}", productId, e);
            evict(productId);
            return Optional.empty();
        }
    }

    public void put(ProductDTO product) {
        if (product == null || product.getId() == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(
                    key(product.getId()),
                    objectMapper.writeValueAsString(product),
                    ttlSeconds,
                    TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize product cache: id={}", product.getId(), e);
        }
    }

    public void evict(Long productId) {
        if (productId != null) {
            redisTemplate.delete(key(productId));
        }
    }

    private String key(Long productId) {
        return KEY_PREFIX + productId;
    }
}
