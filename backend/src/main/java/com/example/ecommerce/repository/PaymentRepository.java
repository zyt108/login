package com.example.ecommerce.repository;

import com.example.ecommerce.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTransactionId(String transactionId);

    Optional<Payment> findByOrderIdAndStatus(String orderId, String status);

    List<Payment> findByStatusAndCreatedAtBefore(String status, LocalDateTime createdAt);
}
