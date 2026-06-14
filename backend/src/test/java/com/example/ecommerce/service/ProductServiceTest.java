package com.example.ecommerce.service;

import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.request.CreateProductRequest;
import com.example.ecommerce.dto.request.UpdateProductRequest;
import com.example.ecommerce.dto.response.ProductDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.CategoryRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.service.cache.ProductCacheService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private ObjectProvider<ProductCacheService> productCacheService;

    @InjectMocks
    private ProductService productService;

    @BeforeEach
    void setUp() {
        when(productCacheService.getIfAvailable()).thenReturn(null);
    }

    @Test
    void getProductById_shouldReturnProduct_whenExists() {
        Product product = buildProduct(1L, "耳机", 100);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductDTO result = productService.getProductById(1L);

        assertThat(result.getName()).isEqualTo("耳机");
        assertThat(result.getStock()).isEqualTo(100);
    }

    @Test
    void getProductById_shouldReturnCachedProduct_whenCacheHit() {
        ProductDTO cached = ProductDTO.builder().id(1L).name("缓存耳机").stock(50).build();
        ProductCacheService cache = org.mockito.Mockito.mock(ProductCacheService.class);
        when(productCacheService.getIfAvailable()).thenReturn(cache);
        when(cache.get(1L)).thenReturn(Optional.of(cached));

        ProductDTO result = productService.getProductById(1L);

        assertThat(result.getName()).isEqualTo("缓存耳机");
    }

    @Test
    void getProductById_shouldThrow_whenDeleted() {
        Product product = buildProduct(1L, "耳机", 100);
        product.setDeleted(true);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> productService.getProductById(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createProduct_shouldSaveProduct() {
        CreateProductRequest request = new CreateProductRequest(
                "键盘", "机械键盘", new BigDecimal("399.00"), 20, 1L, Collections.emptyList());
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(2L);
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(LocalDateTime.now());
            return product;
        });

        ProductDTO result = productService.createProduct(request);

        assertThat(result.getName()).isEqualTo("键盘");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void updateProductForMerchant_shouldThrow_whenNotOwner() {
        Product product = buildProduct(1L, "耳机", 100);
        product.setMerchantId(2L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> productService.updateProductForMerchant(1L, 1L, new UpdateProductRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("无权操作该商品");
    }

    @Test
    void deleteProduct_shouldMarkDeleted() {
        Product product = buildProduct(1L, "耳机", 100);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        assertThat(product.getDeleted()).isTrue();
        verify(productRepository).save(product);
    }

    @Test
    void decreaseStock_shouldThrowBusinessException_onOptimisticLock() {
        Product product = buildProduct(1L, "耳机", 5);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenThrow(new OptimisticLockingFailureException("conflict"));

        assertThatThrownBy(() -> productService.decreaseStock(1L, 1))
                .isInstanceOf(BusinessException.class)
                .hasMessage("库存更新冲突，请重试");
    }

    @Test
    void getProductsByMerchant_shouldReturnPage() {
        Product product = buildProduct(1L, "耳机", 100);
        product.setMerchantId(9L);
        Page<Product> page = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findByMerchantIdAndDeletedFalse(9L, PageRequest.of(0, 10))).thenReturn(page);

        Page<ProductDTO> result = productService.getProductsByMerchant(9L, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getMerchantId()).isEqualTo(9L);
    }

    @Test
    void getProducts_shouldFilterByCategory() {
        Product product = buildProduct(1L, "耳机", 100);
        Page<Product> page = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findByCategoryIdAndDeletedFalse(2L, PageRequest.of(0, 10))).thenReturn(page);

        Page<ProductDTO> result = productService.getProducts(2L, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void searchProducts_shouldReturnMatchingProducts() {
        Product product = buildProduct(1L, "蓝牙耳机", 100);
        when(productRepository.searchByKeyword("耳机", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(product)));

        Page<ProductDTO> result = productService.searchProducts("耳机", PageRequest.of(0, 10));

        assertThat(result.getContent().get(0).getName()).contains("耳机");
    }

    @Test
    void updateProduct_shouldUpdateFields() {
        Product product = buildProduct(1L, "耳机", 100);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        UpdateProductRequest request = new UpdateProductRequest();
        request.setName("新耳机");
        request.setPrice(new BigDecimal("199.00"));

        ProductDTO result = productService.updateProduct(1L, request);

        assertThat(result.getName()).isEqualTo("新耳机");
    }

    @Test
    void createProductForMerchant_shouldSetMerchantId() {
        CreateProductRequest request = new CreateProductRequest(
                "商家商品", "描述", new BigDecimal("99.00"), 10, 1L, Collections.emptyList());
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(3L);
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(LocalDateTime.now());
            return product;
        });

        ProductDTO result = productService.createProductForMerchant(5L, request);

        assertThat(result.getMerchantId()).isEqualTo(5L);
    }

    @Test
    void deleteProductForMerchant_shouldMarkDeleted() {
        Product product = buildProduct(1L, "耳机", 100);
        product.setMerchantId(5L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deleteProductForMerchant(5L, 1L);

        assertThat(product.getDeleted()).isTrue();
    }

    @Test
    void increaseStock_shouldAddQuantity() {
        Product product = buildProduct(1L, "耳机", 5);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        productService.increaseStock(1L, 3);

        assertThat(product.getStock()).isEqualTo(8);
    }

    private Product buildProduct(Long id, String name, int stock) {
        return Product.builder()
                .id(id)
                .name(name)
                .price(new BigDecimal("100.00"))
                .stock(stock)
                .deleted(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
