package com.example.ecommerce.service.notify;

import org.junit.jupiter.api.Test;

class SimulatedNotifySenderTest {

    @Test
    void simulatedEmailSender_shouldSendWithoutError() {
        new SimulatedEmailSender().send("user@example.com", "Reset", "code=123456");
    }

    @Test
    void simulatedSmsSender_shouldSendWithoutError() {
        new SimulatedSmsSender().send("13800138000", "Your order has shipped");
    }
}
