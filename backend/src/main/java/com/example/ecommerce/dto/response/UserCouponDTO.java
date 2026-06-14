package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponDTO {

    private Long id;
    private Long couponId;
    private String status;
    private String claimedAt;
    private String usedAt;
    private CouponDTO coupon;
}
