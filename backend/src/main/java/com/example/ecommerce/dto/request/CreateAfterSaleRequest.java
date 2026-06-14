package com.example.ecommerce.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAfterSaleRequest {

    @NotNull(message = "Order item ID is required")
    private Long orderItemId;

    @NotBlank(message = "After sale type is required")
    private String type;

    @NotBlank(message = "Reason is required")
    private String reason;

    private List<String> images;
}
