package com.example.ecommerce.dto.request;

import javax.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProductRequest {

    private String name;

    private String description;

    @Positive(message = "商品价格必须大于0")
    private BigDecimal price;

    private Integer stock;

    private Long categoryId;

    private List<String> images;
}
