package com.example.ecommerce.repository;

import com.example.ecommerce.domain.Coupon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Page<Coupon> findByEnabledTrue(Pageable pageable);
    
    @Query("SELECT c FROM Coupon c WHERE c.enabled = true AND c.startTime <= :now AND c.endTime >= :now")
    List<Coupon> findAvailableCoupons(@Param("now") LocalDateTime now);
}
