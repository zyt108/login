package com.example.ecommerce.repository;

import com.example.ecommerce.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByDeletedFalse(Pageable pageable);

    Page<Product> findByCategoryIdAndDeletedFalse(Long categoryId, Pageable pageable);

    Page<Product> findByMerchantIdAndDeletedFalse(Long merchantId, Pageable pageable);

    long countByMerchantIdAndDeletedFalse(Long merchantId);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Product> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.id IN :ids")
    List<Product> findByIds(@Param("ids") List<Long> ids);

    long countByDeletedFalse();

    long countByDeletedFalseAndStockLessThanEqual(Integer stock);

    Page<Product> findByDeletedFalseAndStockLessThanEqual(Integer stock, Pageable pageable);
}
