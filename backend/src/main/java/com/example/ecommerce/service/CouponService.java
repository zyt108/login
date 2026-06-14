package com.example.ecommerce.service;

import com.example.ecommerce.domain.Coupon;
import com.example.ecommerce.domain.UserCoupon;
import com.example.ecommerce.dto.request.CreateCouponRequest;
import com.example.ecommerce.dto.response.CouponDTO;
import com.example.ecommerce.dto.response.UserCouponDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.CouponRepository;
import com.example.ecommerce.repository.UserCouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final UserCouponRepository userCouponRepository;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    public Page<CouponDTO> getCoupons(Pageable pageable) {
        return couponRepository.findByEnabledTrue(pageable)
                .map(this::toCouponDTO);
    }

    public Page<CouponDTO> getAllCoupons(Pageable pageable) {
        return couponRepository.findAll(pageable)
                .map(this::toCouponDTO);
    }

    public List<CouponDTO> getAvailableCoupons() {
        return couponRepository.findAvailableCoupons(LocalDateTime.now()).stream()
                .map(this::toCouponDTO)
                .collect(Collectors.toList());
    }

    public List<UserCouponDTO> getMyCoupons(Long userId) {
        return userCouponRepository.findByUserIdAndStatus(userId, UserCoupon.STATUS_CLAIMED).stream()
                .map(this::toUserCouponDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserCouponDTO claimCoupon(Long userId, Long couponId) {
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", couponId));

        LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(coupon.getEnabled())) {
            throw new BusinessException("优惠券不可用");
        }
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            throw new BusinessException("优惠券不在有效期内");
        }
        if (coupon.getTotalQuantity() > 0
                && userCouponRepository.countByCouponId(couponId) >= coupon.getTotalQuantity()) {
            throw new BusinessException("优惠券已领完");
        }
        if (userCouponRepository.countByUserIdAndCouponId(userId, couponId) >= coupon.getPerUserLimit()) {
            throw new BusinessException("已达到领取上限");
        }

        UserCoupon userCoupon = UserCoupon.builder()
                .userId(userId)
                .couponId(couponId)
                .status(UserCoupon.STATUS_CLAIMED)
                .build();
        UserCoupon saved = userCouponRepository.save(userCoupon);
        log.info("Coupon claimed: userId={}, couponId={}", userId, couponId);
        return toUserCouponDTO(saved);
    }

    public CouponDTO getCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        return toCouponDTO(coupon);
    }

    @Transactional
    public CouponDTO createCoupon(CreateCouponRequest request) {
        Coupon coupon = Coupon.builder()
                .name(request.getName())
                .description(request.getDescription())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .minAmount(request.getMinAmount())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .totalQuantity(request.getTotalQuantity() != null ? request.getTotalQuantity() : 0)
                .usedQuantity(0)
                .perUserLimit(request.getPerUserLimit() != null ? request.getPerUserLimit() : 1)
                .enabled(request.getEnabled() != null ? request.getEnabled() : true)
                .build();

        Coupon saved = couponRepository.save(coupon);
        log.info("Coupon created: {}", saved.getId());
        return toCouponDTO(saved);
    }

    @Transactional
    public CouponDTO updateCoupon(Long id, CreateCouponRequest request) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));

        if (request.getName() != null) {
            coupon.setName(request.getName());
        }
        if (request.getDescription() != null) {
            coupon.setDescription(request.getDescription());
        }
        if (request.getDiscountType() != null) {
            coupon.setDiscountType(request.getDiscountType());
        }
        if (request.getDiscountValue() != null) {
            coupon.setDiscountValue(request.getDiscountValue());
        }
        if (request.getMinAmount() != null) {
            coupon.setMinAmount(request.getMinAmount());
        }
        if (request.getStartTime() != null) {
            coupon.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            coupon.setEndTime(request.getEndTime());
        }
        if (request.getTotalQuantity() != null) {
            coupon.setTotalQuantity(request.getTotalQuantity());
        }
        if (request.getPerUserLimit() != null) {
            coupon.setPerUserLimit(request.getPerUserLimit());
        }
        if (request.getEnabled() != null) {
            coupon.setEnabled(request.getEnabled());
        }

        Coupon updated = couponRepository.save(coupon);
        log.info("Coupon updated: {}", id);
        return toCouponDTO(updated);
    }

    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        coupon.setEnabled(false);
        couponRepository.save(coupon);
        log.info("Coupon disabled: {}", id);
    }

    private UserCouponDTO toUserCouponDTO(UserCoupon userCoupon) {
        CouponDTO coupon = couponRepository.findById(userCoupon.getCouponId())
                .map(this::toCouponDTO)
                .orElse(null);
        return UserCouponDTO.builder()
                .id(userCoupon.getId())
                .couponId(userCoupon.getCouponId())
                .status(userCoupon.getStatus())
                .claimedAt(userCoupon.getClaimedAt().format(FORMATTER))
                .usedAt(userCoupon.getUsedAt() != null ? userCoupon.getUsedAt().format(FORMATTER) : null)
                .coupon(coupon)
                .build();
    }

    private CouponDTO toCouponDTO(Coupon coupon) {
        return CouponDTO.builder()
                .id(coupon.getId())
                .name(coupon.getName())
                .description(coupon.getDescription())
                .discountType(coupon.getDiscountType())
                .discountValue(coupon.getDiscountValue())
                .minAmount(coupon.getMinAmount())
                .startTime(coupon.getStartTime())
                .endTime(coupon.getEndTime())
                .totalQuantity(coupon.getTotalQuantity())
                .usedQuantity(coupon.getUsedQuantity())
                .perUserLimit(coupon.getPerUserLimit())
                .enabled(coupon.getEnabled())
                .build();
    }
}
