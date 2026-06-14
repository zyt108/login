package com.example.ecommerce.service.notify;

public interface EmailSender {

    void send(String to, String subject, String content);
}
