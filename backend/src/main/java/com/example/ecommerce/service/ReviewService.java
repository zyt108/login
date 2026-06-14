package com.example.ecommerce.service;

import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Review;
import com.example.ecommerce.dto.request.CreateReviewRequest;
import com.example.ecommerce.dto.response.ReviewDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.ReviewRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    public Page<ReviewDTO> getProductReviews(Long productId, Pageable pageable) {
        return reviewRepository.findByProductIdAndDeletedFalse(productId, pageable)
                .map(this::toReviewDTO);
    }

    public Page<ReviewDTO> getUserReviews(Long userId, Pageable pageable) {
        return reviewRepository.findByUserIdAndDeletedFalse(userId, pageable)
                .map(this::toReviewDTO);
    }

    @Transactional
    public ReviewDTO createReview(Long userId, CreateReviewRequest request) {
        OrderItem orderItem = orderItemRepository.findById(request.getOrderItemId())
                .orElseThrow(() -> new ResourceNotFoundException("OrderItem", request.getOrderItemId()));

        if (!userId.equals(orderItem.getUserId())) {
            throw new BusinessException("Unauthorized to review this order item");
        }

        if (reviewRepository.existsByOrderItemId(request.getOrderItemId())) {
            throw new BusinessException("Review already exists for this order item");
        }

        Review review = Review.builder()
                .orderItemId(request.getOrderItemId())
                .productId(orderItem.getProductId())
                .userId(userId)
                .orderId(orderItem.getOrderId())
                .rating(request.getRating())
                .content(request.getContent())
                .images(toJson(request.getImages()))
                .build();

        Review savedReview = reviewRepository.save(review);
        log.info("Review created: userId={}, productId={}", userId, orderItem.getProductId());
        return toReviewDTO(savedReview);
    }

    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", reviewId));

        if (!userId.equals(review.getUserId())) {
            throw new BusinessException("Unauthorized to delete this review");
        }

        review.setDeleted(true);
        reviewRepository.save(review);
        log.info("Review deleted: userId={}, reviewId={}", userId, reviewId);
    }

    private ReviewDTO toReviewDTO(Review review) {
        String productName = productRepository.findById(review.getProductId())
                .filter(product -> !Boolean.TRUE.equals(product.getDeleted()))
                .map(product -> product.getName())
                .orElse(null);

        return ReviewDTO.builder()
                .id(review.getId())
                .productId(review.getProductId())
                .productName(productName)
                .userId(review.getUserId())
                .orderId(review.getOrderId())
                .rating(review.getRating())
                .content(review.getContent())
                .images(fromJson(review.getImages()))
                .createdAt(review.getCreatedAt().format(FORMATTER))
                .build();
    }

    private String toJson(List<String> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            log.error("JSON serialization failed", e);
            return null;
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            log.error("JSON deserialization failed", e);
            return Collections.emptyList();
        }
    }
}
