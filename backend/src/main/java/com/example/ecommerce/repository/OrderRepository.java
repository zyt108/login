package com.example.ecommerce.repository;

import com.example.ecommerce.domain.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    Page<Order> findByUserId(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatus(Long userId, String status, Pageable pageable);

    Page<Order> findByStatus(String status, Pageable pageable);

    Optional<Order> findByIdAndUserId(String id, Long userId);

    long countByStatus(String status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o "
            + "WHERE o.status IN ('PAID', 'SHIPPED', 'COMPLETED')")
    java.math.BigDecimal sumPaidRevenue();

    @Query("SELECT DISTINCT o FROM Order o JOIN o.items i "
            + "WHERE i.productId IN (SELECT p.id FROM Product p "
            + "WHERE p.merchantId = :merchantId AND p.deleted = false) "
            + "AND (:status IS NULL OR :status = '' OR o.status = :status)")
    Page<Order> findByMerchantProducts(@Param("merchantId") Long merchantId,
                                       @Param("status") String status,
                                       Pageable pageable);

    List<Order> findByStatusOrderByCreatedAtDesc(String status);

    @Query("SELECT DISTINCT o FROM Order o JOIN o.items i "
            + "WHERE i.productId IN (SELECT p.id FROM Product p "
            + "WHERE p.merchantId = :merchantId AND p.deleted = false) "
            + "AND (:status IS NULL OR :status = '' OR o.status = :status) "
            + "ORDER BY o.createdAt DESC")
    List<Order> findAllByMerchantProducts(@Param("merchantId") Long merchantId,
                                          @Param("status") String status);

    List<Order> findByStatusAndCreatedAtBefore(String status, java.time.LocalDateTime createdAt);

    @Query("SELECT CASE WHEN COUNT(DISTINCT o) > 0 THEN true ELSE false END FROM Order o "
            + "JOIN o.items i WHERE o.id = :orderId AND i.productId IN "
            + "(SELECT p.id FROM Product p WHERE p.merchantId = :merchantId AND p.deleted = false)")
    boolean existsByMerchantOrder(@Param("merchantId") Long merchantId, @Param("orderId") String orderId);
}
