package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsDTO {

    private String orderId;

    private String trackingNo;

    private String carrier;

    private String status;

    private List<LogisticsTraceDTO> traces;
}
