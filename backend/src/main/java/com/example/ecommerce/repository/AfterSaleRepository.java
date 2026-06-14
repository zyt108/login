package com.example.ecommerce.repository;

import com.example.ecommerce.domain.AfterSale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AfterSaleRepository extends JpaRepository<AfterSale, Long> {
    Page<AfterSale> findByUserId(Long userId, Pageable pageable);
    Page<AfterSale> findByStatus(String status, Pageable pageable);
    Optional<AfterSale> findByIdAndUserId(Long id, Long userId);
    List<AfterSale> findByOrderId(String orderId);
    long countByStatus(String status);

    @Query("SELECT a FROM AfterSale a WHERE a.productId IN "
            + "(SELECT p.id FROM Product p WHERE p.merchantId = :merchantId AND p.deleted = false) "
            + "AND (:status IS NULL OR :status = '' OR a.status = :status)")
    Page<AfterSale> findByMerchantId(@Param("merchantId") Long merchantId,
                                     @Param("status") String status,
                                     Pageable pageable);

    @Query("SELECT COUNT(a) FROM AfterSale a WHERE a.productId IN "
            + "(SELECT p.id FROM Product p WHERE p.merchantId = :merchantId AND p.deleted = false) "
            + "AND a.status = :status")
    long countByMerchantIdAndStatus(@Param("merchantId") Long merchantId, @Param("status") String status);
}
