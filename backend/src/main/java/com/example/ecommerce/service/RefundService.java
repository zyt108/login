package com.example.ecommerce.service;

import com.example.ecommerce.domain.AfterSale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RefundService {

    public void processRefund(AfterSale afterSale) {
        log.info("[REFUND-API] refund afterSaleId={} orderId={} amount={} type={}",
                afterSale.getId(), afterSale.getOrderId(), afterSale.getRefundAmount(), afterSale.getType());
    }
}
