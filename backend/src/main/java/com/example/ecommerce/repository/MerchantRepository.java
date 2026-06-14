package com.example.ecommerce.repository;

import com.example.ecommerce.domain.Merchant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MerchantRepository extends JpaRepository<Merchant, Long> {
    Optional<Merchant> findByEmail(String email);
    boolean existsByEmail(String email);
    Page<Merchant> findByStatus(String status, Pageable pageable);
    Page<Merchant> findAll(Pageable pageable);
    long countByStatus(String status);
}
