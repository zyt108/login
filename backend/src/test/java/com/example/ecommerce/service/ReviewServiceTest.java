package com.example.ecommerce.service;

import com.example.ecommerce.domain.OrderItem;
import com.example.ecommerce.domain.Product;
import com.example.ecommerce.domain.Review;
import com.example.ecommerce.dto.request.CreateReviewRequest;
import com.example.ecommerce.dto.response.ReviewDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.ReviewRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ProductRepository productRepository;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(
                reviewRepository, orderItemRepository, productRepository, new ObjectMapper());
    }

    @Test
    void getProductReviews_shouldReturnPage() {
        Review review = buildReview(1L, 10L);
        Page<Review> page = new PageImpl<>(Collections.singletonList(review));
        when(reviewRepository.findByProductIdAndDeletedFalse(1L, PageRequest.of(0, 10))).thenReturn(page);
        when(productRepository.findById(1L)).thenReturn(Optional.of(Product.builder()
                .id(1L).name("耳机").deleted(false).build()));

        Page<ReviewDTO> result = reviewService.getProductReviews(1L, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getProductName()).isEqualTo("耳机");
    }

    @Test
    void createReview_shouldThrow_whenUnauthorized() {
        OrderItem orderItem = OrderItem.builder()
                .id(1L).userId(2L).productId(1L).orderId("ORD001").build();
        when(orderItemRepository.findById(1L)).thenReturn(Optional.of(orderItem));

        CreateReviewRequest request = new CreateReviewRequest(1L, 5, "很好", Collections.emptyList());

        assertThatThrownBy(() -> reviewService.createReview(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Unauthorized to review this order item");
    }

    @Test
    void createReview_shouldSaveReview() {
        OrderItem orderItem = OrderItem.builder()
                .id(1L).userId(1L).productId(2L).orderId("ORD001").build();
        when(orderItemRepository.findById(1L)).thenReturn(Optional.of(orderItem));
        when(reviewRepository.existsByOrderItemId(1L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review review = invocation.getArgument(0);
            review.setId(10L);
            review.setCreatedAt(LocalDateTime.now());
            return review;
        });
        when(productRepository.findById(2L)).thenReturn(Optional.of(Product.builder()
                .id(2L).name("键盘").deleted(false).build()));

        CreateReviewRequest request = new CreateReviewRequest(1L, 5, "满意", Arrays.asList("img1.jpg"));
        ReviewDTO result = reviewService.createReview(1L, request);

        assertThat(result.getRating()).isEqualTo(5);
        assertThat(result.getImages()).contains("img1.jpg");
    }

    @Test
    void deleteReview_shouldThrow_whenUnauthorized() {
        Review review = buildReview(1L, 2L);
        when(reviewRepository.findById(10L)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.deleteReview(1L, 10L))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deleteReview_shouldMarkDeleted() {
        Review review = buildReview(1L, 1L);
        when(reviewRepository.findById(10L)).thenReturn(Optional.of(review));

        reviewService.deleteReview(1L, 10L);

        assertThat(review.getDeleted()).isTrue();
        verify(reviewRepository).save(review);
    }

    @Test
    void getUserReviews_shouldReturnPage() {
        Review review = buildReview(1L, 1L);
        when(reviewRepository.findByUserIdAndDeletedFalse(1L, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(review)));
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        Page<ReviewDTO> result = reviewService.getUserReviews(1L, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    private Review buildReview(Long productId, Long userId) {
        return Review.builder()
                .id(10L)
                .productId(productId)
                .userId(userId)
                .orderId("ORD001")
                .orderItemId(1L)
                .rating(5)
                .content("好")
                .deleted(false)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
