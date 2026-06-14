package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantDTO {

    private Long id;
    private String name;
    private String email;
    private String contactName;
    private String phone;
    private String address;
    private String businessLicense;
    private String status;
    private String rejectReason;
    private String createdAt;
}
