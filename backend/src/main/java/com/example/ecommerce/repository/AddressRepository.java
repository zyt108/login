package com.example.ecommerce.repository;

import com.example.ecommerce.domain.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserIdAndDeletedFalse(Long userId);
    Optional<Address> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);
    Optional<Address> findByUserIdAndIsDefaultTrueAndDeletedFalse(Long userId);
    int countByUserIdAndDeletedFalse(Long userId);
}
