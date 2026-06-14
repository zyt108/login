package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewDTO {

    private Long id;
    private Long productId;
    private Long userId;
    private String orderId;
    private Integer rating;
    private String content;
    private String productName;

    private List<String> images;
    private String createdAt;
}
