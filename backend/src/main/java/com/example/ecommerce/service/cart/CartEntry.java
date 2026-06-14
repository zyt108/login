package com.example.ecommerce.service.cart;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartEntry {

    /** API 层使用的条目 ID（JPA 为 cart_item.id，Redis 为 productId） */
    private Long entryId;

    private Long productId;

    private Integer quantity;
}
