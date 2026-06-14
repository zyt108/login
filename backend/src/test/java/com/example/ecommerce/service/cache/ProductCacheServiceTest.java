package com.example.ecommerce.service.cache;

import com.example.ecommerce.dto.response.ProductDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private ProductCacheService productCacheService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(productCacheService, "ttlSeconds", 300L);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void get_shouldReturnEmpty_whenCacheMiss() {
        when(valueOperations.get("product:detail:1")).thenReturn(null);

        Optional<ProductDTO> result = productCacheService.get(1L);

        assertThat(result).isEmpty();
    }

    @Test
    void get_shouldReturnProduct_whenCacheHit() throws Exception {
        ProductDTO product = ProductDTO.builder()
                .id(1L)
                .name("耳机")
                .price(new BigDecimal("99.00"))
                .build();
        String json = new ObjectMapper().writeValueAsString(product);
        when(valueOperations.get("product:detail:1")).thenReturn(json);

        Optional<ProductDTO> result = productCacheService.get(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("耳机");
    }

    @Test
    void get_shouldEvictAndReturnEmpty_whenJsonInvalid() {
        when(valueOperations.get("product:detail:1")).thenReturn("{invalid-json");

        Optional<ProductDTO> result = productCacheService.get(1L);

        assertThat(result).isEmpty();
        verify(redisTemplate).delete("product:detail:1");
    }

    @Test
    void put_shouldStoreProduct_whenValid() {
        ProductDTO product = ProductDTO.builder()
                .id(2L)
                .name("键盘")
                .price(new BigDecimal("199.00"))
                .build();

        productCacheService.put(product);

        verify(valueOperations).set(
                eq("product:detail:2"),
                org.mockito.ArgumentMatchers.anyString(),
                eq(300L),
                eq(TimeUnit.SECONDS));
    }

    @Test
    void put_shouldSkip_whenProductNull() {
        productCacheService.put(null);
    }

    @Test
    void put_shouldSkip_whenProductIdNull() {
        productCacheService.put(ProductDTO.builder().name("无ID").build());
    }

    @Test
    void evict_shouldDeleteKey_whenProductIdPresent() {
        productCacheService.evict(5L);

        verify(redisTemplate).delete("product:detail:5");
    }

    @Test
    void evict_shouldSkip_whenProductIdNull() {
        productCacheService.evict(null);
    }
}
