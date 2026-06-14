package com.example.ecommerce.service.logistics;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.dto.response.LogisticsDTO;

public interface LogisticsProvider {

    LogisticsDTO query(Order order);
}
