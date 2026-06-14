package com.example.ecommerce.controller;

import com.example.ecommerce.dto.request.CreateCouponRequest;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.common.SecurityUtils;
import com.example.ecommerce.dto.response.CouponDTO;
import com.example.ecommerce.dto.response.UserCouponDTO;
import com.example.ecommerce.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
@Validated
@Tag(name = "Coupon", description = "优惠券管理")
public class CouponController {

    private final CouponService couponService;

    @GetMapping
    @Operation(summary = "获取优惠券列表")
    public ResponseEntity<ApiResponse<Page<CouponDTO>>> getCoupons(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "false") boolean all) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<CouponDTO> coupons = all ? couponService.getAllCoupons(pageable) : couponService.getCoupons(pageable);
        return ResponseEntity.ok(ApiResponse.success(coupons));
    }

    @GetMapping("/available")
    @Operation(summary = "获取可用优惠券")
    public ResponseEntity<ApiResponse<List<CouponDTO>>> getAvailableCoupons() {
        List<CouponDTO> coupons = couponService.getAvailableCoupons();
        return ResponseEntity.ok(ApiResponse.success(coupons));
    }

    @GetMapping("/my")
    @Operation(summary = "获取我的优惠券")
    public ResponseEntity<ApiResponse<List<UserCouponDTO>>> getMyCoupons(Authentication authentication) {
        Long userId = SecurityUtils.getUserId(authentication);
        List<UserCouponDTO> coupons = couponService.getMyCoupons(userId);
        return ResponseEntity.ok(ApiResponse.success(coupons));
    }

    @PostMapping("/{id}/claim")
    @Operation(summary = "领取优惠券")
    public ResponseEntity<ApiResponse<UserCouponDTO>> claimCoupon(
            Authentication authentication,
            @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId(authentication);
        UserCouponDTO userCoupon = couponService.claimCoupon(userId, id);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(userCoupon));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取优惠券详情")
    public ResponseEntity<ApiResponse<CouponDTO>> getCoupon(@PathVariable("id") Long id) {
        CouponDTO coupon = couponService.getCoupon(id);
        return ResponseEntity.ok(ApiResponse.success(coupon));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "创建优惠券")
    public ResponseEntity<ApiResponse<CouponDTO>> createCoupon(@Valid @RequestBody CreateCouponRequest request) {
        CouponDTO coupon = couponService.createCoupon(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(coupon));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新优惠券")
    public ResponseEntity<ApiResponse<CouponDTO>> updateCoupon(
            @PathVariable Long id,
            @Valid @RequestBody CreateCouponRequest request) {
        CouponDTO coupon = couponService.updateCoupon(id, request);
        return ResponseEntity.ok(ApiResponse.success(coupon));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除优惠券")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
