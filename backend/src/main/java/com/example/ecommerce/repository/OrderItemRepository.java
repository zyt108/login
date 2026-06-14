package com.example.ecommerce.repository;

import com.example.ecommerce.domain.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(String orderId);

    @Query("SELECT COUNT(DISTINCT i.orderId) FROM OrderItem i WHERE i.productId IN "
            + "(SELECT p.id FROM Product p WHERE p.merchantId = :merchantId AND p.deleted = false)")
    long countDistinctOrdersByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT COALESCE(SUM(i.price * i.quantity), 0) FROM OrderItem i "
            + "WHERE i.productId IN (SELECT p.id FROM Product p "
            + "WHERE p.merchantId = :merchantId AND p.deleted = false) "
            + "AND i.orderId IN (SELECT o.id FROM Order o "
            + "WHERE o.status IN ('PAID', 'SHIPPED', 'COMPLETED'))")
    BigDecimal sumRevenueByMerchantId(@Param("merchantId") Long merchantId);
}
