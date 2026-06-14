package com.example.ecommerce.dto.request;

import javax.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    @NotBlank(message = "收货地址不能为空")
    private String address;

    @NotBlank(message = "联系电话不能为空")
    private String phone;

    private String remark;

    private Long couponId;
}
