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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private UserCouponRepository userCouponRepository;

    @InjectMocks
    private CouponService couponService;

    @Test
    void claimCoupon_shouldCreateUserCoupon_whenValid() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(userCouponRepository.countByCouponId(1L)).thenReturn(10L);
        when(userCouponRepository.countByUserIdAndCouponId(1L, 1L)).thenReturn(0L);
        when(userCouponRepository.save(any(UserCoupon.class))).thenAnswer(invocation -> {
            UserCoupon userCoupon = invocation.getArgument(0);
            userCoupon.setId(10L);
            userCoupon.setClaimedAt(LocalDateTime.now());
            return userCoupon;
        });
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        UserCouponDTO result = couponService.claimCoupon(1L, 1L);

        assertThat(result.getCouponId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(UserCoupon.STATUS_CLAIMED);
        verify(userCouponRepository).save(any(UserCoupon.class));
    }

    @Test
    void claimCoupon_shouldThrow_whenPerUserLimitReached() {
        Coupon coupon = buildCoupon(1L, 100, 1);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(userCouponRepository.countByCouponId(1L)).thenReturn(0L);
        when(userCouponRepository.countByUserIdAndCouponId(1L, 1L)).thenReturn(1L);

        assertThatThrownBy(() -> couponService.claimCoupon(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已达到领取上限");
    }

    @Test
    void claimCoupon_shouldThrow_whenSoldOut() {
        Coupon coupon = buildCoupon(1L, 5, 2);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(userCouponRepository.countByCouponId(1L)).thenReturn(5L);

        assertThatThrownBy(() -> couponService.claimCoupon(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("优惠券已领完");
    }

    @Test
    void getMyCoupons_shouldReturnClaimedCoupons() {
        UserCoupon userCoupon = UserCoupon.builder()
                .id(1L)
                .userId(2L)
                .couponId(3L)
                .status(UserCoupon.STATUS_CLAIMED)
                .claimedAt(LocalDateTime.now())
                .build();
        Coupon coupon = buildCoupon(3L, 100, 1);
        when(userCouponRepository.findByUserIdAndStatus(2L, UserCoupon.STATUS_CLAIMED))
                .thenReturn(Collections.singletonList(userCoupon));
        when(couponRepository.findById(3L)).thenReturn(Optional.of(coupon));

        assertThat(couponService.getMyCoupons(2L)).hasSize(1);
    }

    @Test
    void getCoupons_shouldReturnEnabledPage() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        when(couponRepository.findByEnabledTrue(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(coupon)));

        assertThat(couponService.getCoupons(PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    @Test
    void getAvailableCoupons_shouldReturnList() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        when(couponRepository.findAvailableCoupons(any(LocalDateTime.class)))
                .thenReturn(Collections.singletonList(coupon));

        assertThat(couponService.getAvailableCoupons()).hasSize(1);
    }

    @Test
    void getCoupon_shouldThrow_whenNotFound() {
        when(couponRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> couponService.getCoupon(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createCoupon_shouldSaveCoupon() {
        LocalDateTime now = LocalDateTime.now();
        CreateCouponRequest request = new CreateCouponRequest(
                "新券", "描述", "FIXED", new BigDecimal("5.00"), BigDecimal.ZERO,
                now.minusDays(1), now.plusDays(10), 100, 1, true);
        when(couponRepository.save(any(Coupon.class))).thenAnswer(invocation -> {
            Coupon coupon = invocation.getArgument(0);
            coupon.setId(5L);
            return coupon;
        });

        CouponDTO result = couponService.createCoupon(request);

        assertThat(result.getName()).isEqualTo("新券");
    }

    @Test
    void updateCoupon_shouldUpdateFields() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(couponRepository.save(coupon)).thenReturn(coupon);

        LocalDateTime now = LocalDateTime.now();
        CreateCouponRequest request = new CreateCouponRequest(
                "更新券", null, null, null, null, now, now.plusDays(5), null, null, false);
        CouponDTO result = couponService.updateCoupon(1L, request);

        assertThat(result.getName()).isEqualTo("更新券");
        assertThat(coupon.getEnabled()).isFalse();
    }

    @Test
    void deleteCoupon_shouldDisableCoupon() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        couponService.deleteCoupon(1L);

        assertThat(coupon.getEnabled()).isFalse();
        verify(couponRepository).save(coupon);
    }

    @Test
    void claimCoupon_shouldThrow_whenDisabled() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        coupon.setEnabled(false);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.claimCoupon(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("优惠券不可用");
    }

    @Test
    void claimCoupon_shouldThrow_whenExpired() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        coupon.setEndTime(LocalDateTime.now().minusDays(1));
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.claimCoupon(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("优惠券不在有效期内");
    }

    @Test
    void getAllCoupons_shouldReturnPage() {
        Coupon coupon = buildCoupon(1L, 100, 2);
        when(couponRepository.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(coupon)));

        assertThat(couponService.getAllCoupons(PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    private Coupon buildCoupon(Long id, int totalQuantity, int perUserLimit) {
        LocalDateTime now = LocalDateTime.now();
        return Coupon.builder()
                .id(id)
                .name("满减券")
                .discountType("FIXED")
                .discountValue(new BigDecimal("10.00"))
                .minAmount(BigDecimal.ZERO)
                .startTime(now.minusDays(1))
                .endTime(now.plusDays(30))
                .totalQuantity(totalQuantity)
                .usedQuantity(0)
                .perUserLimit(perUserLimit)
                .enabled(true)
                .build();
    }
}
