package com.example.ecommerce.service.cart;

import com.example.ecommerce.domain.CartItem;
import com.example.ecommerce.repository.CartItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JpaCartStorageTest {

    @Mock
    private CartItemRepository cartItemRepository;

    @InjectMocks
    private JpaCartStorage jpaCartStorage;

    @Test
    void findByUserId_shouldMapCartItems() {
        CartItem item = CartItem.builder().id(1L).userId(10L).productId(2L).quantity(3).build();
        when(cartItemRepository.findByUserId(10L)).thenReturn(Collections.singletonList(item));

        List<CartEntry> result = jpaCartStorage.findByUserId(10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEntryId()).isEqualTo(1L);
        assertThat(result.get(0).getProductId()).isEqualTo(2L);
    }

    @Test
    void findByEntryId_shouldReturnEntry_whenOwnedByUser() {
        CartItem item = CartItem.builder().id(1L).userId(10L).productId(2L).quantity(3).build();
        when(cartItemRepository.findById(1L)).thenReturn(Optional.of(item));

        Optional<CartEntry> result = jpaCartStorage.findByEntryId(10L, 1L);

        assertThat(result).isPresent();
        assertThat(result.get().getQuantity()).isEqualTo(3);
    }

    @Test
    void findByEntryId_shouldReturnEmpty_whenDifferentUser() {
        CartItem item = CartItem.builder().id(1L).userId(99L).productId(2L).quantity(3).build();
        when(cartItemRepository.findById(1L)).thenReturn(Optional.of(item));

        Optional<CartEntry> result = jpaCartStorage.findByEntryId(10L, 1L);

        assertThat(result).isEmpty();
    }

    @Test
    void saveOrUpdate_shouldUpdateExistingItem() {
        CartItem existing = CartItem.builder().id(1L).userId(10L).productId(2L).quantity(1).build();
        when(cartItemRepository.findByUserIdAndProductId(10L, 2L)).thenReturn(Optional.of(existing));

        jpaCartStorage.saveOrUpdate(10L, 2L, 5);

        assertThat(existing.getQuantity()).isEqualTo(5);
        verify(cartItemRepository).save(existing);
    }

    @Test
    void saveOrUpdate_shouldCreateNewItem_whenNotExists() {
        when(cartItemRepository.findByUserIdAndProductId(10L, 2L)).thenReturn(Optional.empty());

        jpaCartStorage.saveOrUpdate(10L, 2L, 5);

        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    void updateQuantityByEntryId_shouldUpdate_whenOwned() {
        CartItem item = CartItem.builder().id(1L).userId(10L).productId(2L).quantity(1).build();
        when(cartItemRepository.findById(1L)).thenReturn(Optional.of(item));

        jpaCartStorage.updateQuantityByEntryId(10L, 1L, 4);

        assertThat(item.getQuantity()).isEqualTo(4);
        verify(cartItemRepository).save(item);
    }

    @Test
    void updateQuantityByEntryId_shouldThrow_whenNotFound() {
        when(cartItemRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jpaCartStorage.updateQuantityByEntryId(10L, 1L, 4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cart item not found");
    }

    @Test
    void updateQuantityByEntryId_shouldThrow_whenUnauthorized() {
        CartItem item = CartItem.builder().id(1L).userId(99L).productId(2L).quantity(1).build();
        when(cartItemRepository.findById(1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> jpaCartStorage.updateQuantityByEntryId(10L, 1L, 4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unauthorized cart item");
    }

    @Test
    void removeByEntryId_shouldDelete_whenOwned() {
        CartItem item = CartItem.builder().id(1L).userId(10L).productId(2L).quantity(1).build();
        when(cartItemRepository.findById(1L)).thenReturn(Optional.of(item));

        jpaCartStorage.removeByEntryId(10L, 1L);

        verify(cartItemRepository).delete(item);
    }

    @Test
    void removeByEntryId_shouldThrow_whenUnauthorized() {
        CartItem item = CartItem.builder().id(1L).userId(99L).productId(2L).quantity(1).build();
        when(cartItemRepository.findById(1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> jpaCartStorage.removeByEntryId(10L, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unauthorized cart item");
    }

    @Test
    void clear_shouldDeleteByUserId() {
        jpaCartStorage.clear(10L);

        verify(cartItemRepository).deleteByUserId(10L);
    }
}
