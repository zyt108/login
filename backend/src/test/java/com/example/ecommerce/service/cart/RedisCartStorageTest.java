package com.example.ecommerce.service.cart;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RedisCartStorageTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @InjectMocks
    private RedisCartStorage redisCartStorage;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
    }

    @Test
    void findByUserId_shouldReturnEntries() {
        Map<Object, Object> entries = new HashMap<>();
        entries.put("1", "2");
        entries.put("3", "1");
        when(hashOperations.entries("cart:10")).thenReturn(entries);

        List<CartEntry> result = redisCartStorage.findByUserId(10L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getProductId()).isEqualTo(1L);
        assertThat(result.get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    void findByUserId_shouldReturnEmpty_whenNoEntries() {
        when(hashOperations.entries("cart:10")).thenReturn(Collections.emptyMap());

        List<CartEntry> result = redisCartStorage.findByUserId(10L);

        assertThat(result).isEmpty();
    }

    @Test
    void findByEntryId_shouldReturnEntry_whenExists() {
        when(hashOperations.get("cart:10", "5")).thenReturn("3");

        Optional<CartEntry> result = redisCartStorage.findByEntryId(10L, 5L);

        assertThat(result).isPresent();
        assertThat(result.get().getQuantity()).isEqualTo(3);
    }

    @Test
    void findByEntryId_shouldReturnEmpty_whenMissing() {
        when(hashOperations.get("cart:10", "5")).thenReturn(null);

        Optional<CartEntry> result = redisCartStorage.findByEntryId(10L, 5L);

        assertThat(result).isEmpty();
    }

    @Test
    void saveOrUpdate_shouldPutAndExpire() {
        redisCartStorage.saveOrUpdate(10L, 1L, 2);

        verify(hashOperations).put("cart:10", "1", "2");
        verify(redisTemplate).expire("cart:10", 30, TimeUnit.DAYS);
    }

    @Test
    void updateQuantityByEntryId_shouldDelegateToSaveOrUpdate() {
        redisCartStorage.updateQuantityByEntryId(10L, 1L, 4);

        verify(hashOperations).put("cart:10", "1", "4");
    }

    @Test
    void removeByEntryId_shouldDeleteHashField() {
        redisCartStorage.removeByEntryId(10L, 1L);

        verify(hashOperations).delete("cart:10", "1");
    }

    @Test
    void clear_shouldDeleteCartKey() {
        redisCartStorage.clear(10L);

        verify(redisTemplate).delete(eq("cart:10"));
    }
}
