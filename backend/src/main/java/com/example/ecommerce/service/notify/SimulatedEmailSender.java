package com.example.ecommerce.service.notify;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SimulatedEmailSender implements EmailSender {

    @Override
    public void send(String to, String subject, String content) {
        log.info("[EMAIL-SIMULATED] to={} subject={} content={}", to, subject, content);
    }
}
