package com.example.ecommerce.service;

import com.example.ecommerce.domain.Address;
import com.example.ecommerce.dto.request.CreateAddressRequest;
import com.example.ecommerce.dto.response.AddressDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final int MAX_ADDRESSES = 20;

    public List<AddressDTO> getAddresses(Long userId) {
        return addressRepository.findByUserIdAndDeletedFalse(userId).stream()
                .map(this::toAddressDTO)
                .collect(Collectors.toList());
    }

    public AddressDTO getAddress(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserIdAndDeletedFalse(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", addressId));
        return toAddressDTO(address);
    }

    @Transactional
    public AddressDTO createAddress(Long userId, CreateAddressRequest request) {
        if (addressRepository.countByUserIdAndDeletedFalse(userId) >= MAX_ADDRESSES) {
            throw new BusinessException("Maximum addresses limit exceeded");
        }

        Address address = Address.builder()
                .userId(userId)
                .name(request.getName())
                .phone(request.getPhone())
                .province(request.getProvince())
                .city(request.getCity())
                .district(request.getDistrict())
                .detail(request.getDetail())
                .isDefault(request.getIsDefault() != null ? request.getIsDefault() : false)
                .build();

        if (address.getIsDefault()) {
            addressRepository.findByUserIdAndIsDefaultTrueAndDeletedFalse(userId)
                    .ifPresent(existingDefault -> {
                        existingDefault.setIsDefault(false);
                        addressRepository.save(existingDefault);
                    });
        }

        Address savedAddress = addressRepository.save(address);
        log.info("Address created: userId={}, addressId={}", userId, savedAddress.getId());
        return toAddressDTO(savedAddress);
    }

    @Transactional
    public AddressDTO updateAddress(Long userId, Long addressId, CreateAddressRequest request) {
        Address address = addressRepository.findByIdAndUserIdAndDeletedFalse(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", addressId));

        if (request.getName() != null) {
            address.setName(request.getName());
        }
        if (request.getPhone() != null) {
            address.setPhone(request.getPhone());
        }
        if (request.getProvince() != null) {
            address.setProvince(request.getProvince());
        }
        if (request.getCity() != null) {
            address.setCity(request.getCity());
        }
        if (request.getDistrict() != null) {
            address.setDistrict(request.getDistrict());
        }
        if (request.getDetail() != null) {
            address.setDetail(request.getDetail());
        }
        if (request.getIsDefault() != null) {
            if (request.getIsDefault()) {
                addressRepository.findByUserIdAndIsDefaultTrueAndDeletedFalse(userId)
                        .ifPresent(existingDefault -> {
                            existingDefault.setIsDefault(false);
                            addressRepository.save(existingDefault);
                        });
            }
            address.setIsDefault(request.getIsDefault());
        }

        Address updatedAddress = addressRepository.save(address);
        log.info("Address updated: userId={}, addressId={}", userId, addressId);
        return toAddressDTO(updatedAddress);
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserIdAndDeletedFalse(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", addressId));
        address.setDeleted(true);
        addressRepository.save(address);
        log.info("Address deleted: userId={}, addressId={}", userId, addressId);
    }

    public AddressDTO getDefaultAddress(Long userId) {
        return addressRepository.findByUserIdAndIsDefaultTrueAndDeletedFalse(userId)
                .map(this::toAddressDTO)
                .orElse(null);
    }

    private AddressDTO toAddressDTO(Address address) {
        return AddressDTO.builder()
                .id(address.getId())
                .name(address.getName())
                .phone(address.getPhone())
                .province(address.getProvince())
                .city(address.getCity())
                .district(address.getDistrict())
                .detail(address.getDetail())
                .isDefault(address.getIsDefault())
                .createdAt(address.getCreatedAt().format(FORMATTER))
                .build();
    }
}
