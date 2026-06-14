package com.example.ecommerce.service;

import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.request.AddCartItemRequest;
import com.example.ecommerce.dto.request.UpdateCartItemRequest;
import com.example.ecommerce.dto.response.CartDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.service.cart.CartEntry;
import com.example.ecommerce.service.cart.CartStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartStorage cartStorage;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CartService cartService;

    @Test
    void addItem_shouldThrow_whenStockInsufficient() {
        AddCartItemRequest request = new AddCartItemRequest(1L, 5);
        Product product = Product.builder()
                .id(1L)
                .name("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .stock(2)
                .deleted(false)
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> cartService.addItem(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品库存不足");
    }

    @Test
    void addItem_shouldThrow_whenExistingQuantityExceedsStock() {
        AddCartItemRequest request = new AddCartItemRequest(1L, 3);
        Product product = Product.builder()
                .id(1L)
                .name("蓝牙耳机")
                .price(new BigDecimal("299.00"))
                .stock(5)
                .deleted(false)
                .build();
        CartEntry existingEntry = CartEntry.builder()
                .entryId(10L)
                .productId(1L)
                .quantity(3)
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartStorage.findByUserId(1L)).thenReturn(Collections.singletonList(existingEntry));

        assertThatThrownBy(() -> cartService.addItem(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品库存不足");
    }

    @Test
    void getCart_shouldCalculateTotals() {
        CartEntry entry = CartEntry.builder().entryId(1L).productId(1L).quantity(2).build();
        Product product = Product.builder()
                .id(1L).name("耳机").price(new BigDecimal("100.00")).deleted(false).build();
        when(cartStorage.findByUserId(1L)).thenReturn(Collections.singletonList(entry));
        when(productRepository.findByIds(Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(product));

        CartDTO cart = cartService.getCart(1L);

        assertThat(cart.getTotalCount()).isEqualTo(2);
        assertThat(cart.getTotalPrice()).isEqualByComparingTo("200.00");
    }

    @Test
    void addItem_shouldSaveToStorage_whenNotExists() {
        AddCartItemRequest request = new AddCartItemRequest(1L, 1);
        Product product = Product.builder()
                .id(1L).name("耳机").price(new BigDecimal("100.00")).stock(10).deleted(false).build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartStorage.findByUserId(1L)).thenReturn(Collections.emptyList(), Collections.singletonList(
                CartEntry.builder().entryId(1L).productId(1L).quantity(1).build()));
        when(productRepository.findByIds(Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(product));

        cartService.addItem(1L, request);

        verify(cartStorage).saveOrUpdate(1L, 1L, 1);
    }

    @Test
    void updateItem_shouldThrow_whenEntryNotFound() {
        when(cartStorage.findByEntryId(1L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.updateItem(1L, 1L, new UpdateCartItemRequest(2)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void removeItem_shouldDeleteEntry() {
        CartEntry entry = CartEntry.builder().entryId(1L).productId(1L).quantity(1).build();
        when(cartStorage.findByEntryId(1L, 1L)).thenReturn(Optional.of(entry));
        when(cartStorage.findByUserId(1L)).thenReturn(Collections.emptyList());

        cartService.removeItem(1L, 1L);

        verify(cartStorage).removeByEntryId(1L, 1L);
    }

    @Test
    void clearCart_shouldClearStorage() {
        cartService.clearCart(1L);

        verify(cartStorage).clear(1L);
    }

    @Test
    void addItem_shouldThrow_whenProductNotFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.addItem(1L, new AddCartItemRequest(1L, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
