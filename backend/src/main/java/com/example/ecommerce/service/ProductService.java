package com.example.ecommerce.service;

import com.example.ecommerce.domain.Product;
import com.example.ecommerce.dto.request.CreateProductRequest;
import com.example.ecommerce.dto.request.UpdateProductRequest;
import com.example.ecommerce.dto.response.CategoryDTO;
import com.example.ecommerce.dto.response.ProductDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.CategoryRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.service.cache.ProductCacheService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.OptimisticLockingFailureException;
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
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final MerchantRepository merchantRepository;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ProductCacheService> productCacheService;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    public Page<ProductDTO> getProducts(Long categoryId, Pageable pageable) {
        Page<Product> products;
        if (categoryId != null) {
            products = productRepository.findByCategoryIdAndDeletedFalse(categoryId, pageable);
        } else {
            products = productRepository.findByDeletedFalse(pageable);
        }
        return products.map(this::toProductDTO);
    }

    public ProductDTO getProductById(Long id) {
        ProductCacheService cache = productCacheService.getIfAvailable();
        if (cache != null) {
            return cache.get(id).orElseGet(() -> loadAndCacheProduct(id, cache));
        }
        return loadProduct(id);
    }

    private ProductDTO loadAndCacheProduct(Long id, ProductCacheService cache) {
        ProductDTO product = loadProduct(id);
        cache.put(product);
        return product;
    }

    private ProductDTO loadProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        if (product.getDeleted()) {
            throw new ResourceNotFoundException("Product", id);
        }
        return toProductDTO(product);
    }

    public Page<ProductDTO> getProductsByMerchant(Long merchantId, Pageable pageable) {
        return productRepository.findByMerchantIdAndDeletedFalse(merchantId, pageable)
                .map(this::toProductDTO);
    }

    @Transactional
    public ProductDTO createProduct(CreateProductRequest request) {
        return createProduct(request, null);
    }

    @Transactional
    public ProductDTO createProductForMerchant(Long merchantId, CreateProductRequest request) {
        return createProduct(request, merchantId);
    }

    private ProductDTO createProduct(CreateProductRequest request, Long merchantId) {
        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getStock())
                .categoryId(request.getCategoryId())
                .merchantId(merchantId)
                .images(toJson(request.getImages()))
                .build();

        Product savedProduct = productRepository.save(product);
        log.info("Product created: {}, merchantId={}", savedProduct.getName(), merchantId);
        return toProductDTO(savedProduct);
    }

    @Transactional
    public ProductDTO updateProductForMerchant(Long merchantId, Long id, UpdateProductRequest request) {
        Product product = getOwnedProduct(merchantId, id);
        return applyUpdate(product, request);
    }

    @Transactional
    public ProductDTO updateProduct(Long id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        return applyUpdate(product, request);
    }

    private ProductDTO applyUpdate(Product product, UpdateProductRequest request) {

        if (request.getName() != null) {
            product.setName(request.getName());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
        }
        if (request.getStock() != null) {
            product.setStock(request.getStock());
        }
        if (request.getCategoryId() != null) {
            product.setCategoryId(request.getCategoryId());
        }
        if (request.getImages() != null) {
            product.setImages(toJson(request.getImages()));
        }

        Product updatedProduct = productRepository.save(product);
        log.info("Product updated: {}", updatedProduct.getId());
        ProductDTO dto = toProductDTO(updatedProduct);
        evictProductCache(updatedProduct.getId());
        return dto;
    }

    @Transactional
    public void deleteProductForMerchant(Long merchantId, Long id) {
        Product product = getOwnedProduct(merchantId, id);
        product.setDeleted(true);
        productRepository.save(product);
        evictProductCache(id);
        log.info("Product deleted by merchant {}: {}", merchantId, id);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        product.setDeleted(true);
        productRepository.save(product);
        evictProductCache(id);
        log.info("Product deleted: {}", id);
    }

    private void evictProductCache(Long productId) {
        ProductCacheService cache = productCacheService.getIfAvailable();
        if (cache != null) {
            cache.evict(productId);
        }
    }

    private Product getOwnedProduct(Long merchantId, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        if (!merchantId.equals(product.getMerchantId())) {
            throw new BusinessException("无权操作该商品");
        }
        return product;
    }

    public Page<ProductDTO> searchProducts(String keyword, Pageable pageable) {
        Page<Product> products = productRepository.searchByKeyword(keyword, pageable);
        return products.map(this::toProductDTO);
    }

    @Transactional
    public void decreaseStock(Long productId, Integer quantity) {
        try {
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
            if (product.getStock() < quantity) {
                throw new BusinessException("Insufficient stock");
            }
            product.setStock(product.getStock() - quantity);
            productRepository.save(product);
        } catch (OptimisticLockingFailureException ex) {
            throw new BusinessException("库存更新冲突，请重试");
        }
    }

    @Transactional
    public void increaseStock(Long productId, Integer quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        product.setStock(product.getStock() + quantity);
        productRepository.save(product);
    }

    private ProductDTO toProductDTO(Product product) {
        final CategoryDTO[] category = new CategoryDTO[1];
        if (product.getCategoryId() != null) {
            categoryRepository.findById(product.getCategoryId())
                    .ifPresent(c -> category[0] = CategoryDTO.builder()
                            .id(c.getId())
                            .name(c.getName())
                            .build());
        }

        final String[] merchantName = new String[1];
        if (product.getMerchantId() != null) {
            merchantRepository.findById(product.getMerchantId())
                    .ifPresent(m -> merchantName[0] = m.getName());
        }

        return ProductDTO.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .category(category[0])
                .merchantId(product.getMerchantId())
                .merchantName(merchantName[0])
                .images(fromJson(product.getImages()))
                .createdAt(product.getCreatedAt().format(FORMATTER))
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