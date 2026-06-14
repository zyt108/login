package com.example.ecommerce.repository;

import com.example.ecommerce.domain.UserCoupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserCouponRepository extends JpaRepository<UserCoupon, Long> {

    long countByCouponId(Long couponId);

    long countByUserIdAndCouponId(Long userId, Long couponId);

    List<UserCoupon> findByUserIdAndStatus(Long userId, String status);

    Optional<UserCoupon> findByUserIdAndCouponIdAndStatus(Long userId, Long couponId, String status);
}
