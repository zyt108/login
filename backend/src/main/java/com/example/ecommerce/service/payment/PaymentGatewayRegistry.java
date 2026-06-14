package com.example.ecommerce.service.payment;

import com.example.ecommerce.exception.BusinessException;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PaymentGatewayRegistry {

    private final List<PaymentGateway> gateways;
    private Map<String, PaymentGateway> gatewayMap;

    public PaymentGatewayRegistry(List<PaymentGateway> gateways) {
        this.gateways = gateways;
    }

    @PostConstruct
    void init() {
        gatewayMap = gateways.stream()
                .collect(Collectors.toMap(
                        gateway -> gateway.getMethod().toUpperCase(Locale.ROOT),
                        Function.identity()));
    }

    public PaymentGateway getGateway(String method) {
        PaymentGateway gateway = gatewayMap.get(method.toUpperCase(Locale.ROOT));
        if (gateway == null) {
            throw new BusinessException("不支持的支付方式");
        }
        return gateway;
    }
}
