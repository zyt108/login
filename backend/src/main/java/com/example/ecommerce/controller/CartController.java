package com.example.ecommerce.controller;

import com.example.ecommerce.dto.request.AddCartItemRequest;
import com.example.ecommerce.dto.request.UpdateCartItemRequest;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.CartDTO;
import com.example.ecommerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Tag(name = "Cart API", description = "Shopping cart management")
public class CartController {

    private final CartService cartService;

    @GetMapping
    @Operation(summary = "Get cart", description = "Get current user's cart")
    public ResponseEntity<ApiResponse<CartDTO>> getCart(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        CartDTO cart = cartService.getCart(userId);
        return ResponseEntity.ok(ApiResponse.success(cart));
    }

    @PostMapping("/items")
    @Operation(summary = "Add item to cart", description = "Add product to shopping cart")
    public ResponseEntity<ApiResponse<CartDTO>> addItem(
            Authentication authentication,
            @Valid @RequestBody AddCartItemRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        CartDTO cart = cartService.addItem(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Item added", cart));
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Update cart item", description = "Update cart item quantity")
    public ResponseEntity<ApiResponse<CartDTO>> updateItem(
            Authentication authentication,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        CartDTO cart = cartService.updateItem(userId, itemId, request);
        return ResponseEntity.ok(ApiResponse.success("Item updated", cart));
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Remove cart item", description = "Remove item from cart")
    public ResponseEntity<ApiResponse<CartDTO>> removeItem(
            Authentication authentication,
            @PathVariable Long itemId) {
        Long userId = (Long) authentication.getPrincipal();
        CartDTO cart = cartService.removeItem(userId, itemId);
        return ResponseEntity.ok(ApiResponse.success("Item removed", cart));
    }

    @DeleteMapping
    @Operation(summary = "Clear cart", description = "Clear current user's cart")
    public ResponseEntity<ApiResponse<Void>> clearCart(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        cartService.clearCart(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart cleared", null));
    }
}