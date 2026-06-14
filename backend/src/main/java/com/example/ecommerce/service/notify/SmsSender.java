package com.example.ecommerce.service.notify;

public interface SmsSender {

    void send(String phone, String content);
}
