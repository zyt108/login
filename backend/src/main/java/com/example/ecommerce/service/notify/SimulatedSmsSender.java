package com.example.ecommerce.service.notify;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SimulatedSmsSender implements SmsSender {

    @Override
    public void send(String phone, String content) {
        log.info("[SMS-SIMULATED] to={} content={}", phone, content);
    }
}
