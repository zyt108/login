package com.example.ecommerce.service;

import com.example.ecommerce.domain.Address;
import com.example.ecommerce.dto.request.CreateAddressRequest;
import com.example.ecommerce.dto.response.AddressDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.AddressRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    @InjectMocks
    private AddressService addressService;

    @Test
    void getAddresses_shouldReturnUserAddresses() {
        Address address = buildAddress(1L, 10L);
        when(addressRepository.findByUserIdAndDeletedFalse(10L))
                .thenReturn(Collections.singletonList(address));

        assertThat(addressService.getAddresses(10L)).hasSize(1);
    }

    @Test
    void createAddress_shouldThrow_whenLimitExceeded() {
        when(addressRepository.countByUserIdAndDeletedFalse(10L)).thenReturn(20);

        CreateAddressRequest request = new CreateAddressRequest(
                "张三", "13800138000", "北京", "北京", "朝阳", "xx路", false);

        assertThatThrownBy(() -> addressService.createAddress(10L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Maximum addresses limit exceeded");
    }

    @Test
    void createAddress_shouldClearPreviousDefault() {
        when(addressRepository.countByUserIdAndDeletedFalse(10L)).thenReturn(1);
        Address existingDefault = buildAddress(2L, 10L);
        existingDefault.setIsDefault(true);
        when(addressRepository.findByUserIdAndIsDefaultTrueAndDeletedFalse(10L))
                .thenReturn(Optional.of(existingDefault));
        when(addressRepository.save(any(Address.class))).thenAnswer(invocation -> {
            Address address = invocation.getArgument(0);
            if (address.getId() == null) {
                address.setId(3L);
                address.setCreatedAt(LocalDateTime.now());
            }
            return address;
        });

        CreateAddressRequest request = new CreateAddressRequest(
                "李四", "13800138001", "上海", "上海", "浦东", "yy路", true);
        AddressDTO result = addressService.createAddress(10L, request);

        assertThat(result.getIsDefault()).isTrue();
        assertThat(existingDefault.getIsDefault()).isFalse();
    }

    @Test
    void getAddress_shouldThrow_whenNotFound() {
        when(addressRepository.findByIdAndUserIdAndDeletedFalse(1L, 10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.getAddress(10L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAddress_shouldMarkDeleted() {
        Address address = buildAddress(1L, 10L);
        when(addressRepository.findByIdAndUserIdAndDeletedFalse(1L, 10L)).thenReturn(Optional.of(address));

        addressService.deleteAddress(10L, 1L);

        assertThat(address.getDeleted()).isTrue();
        verify(addressRepository).save(address);
    }

    @Test
    void getDefaultAddress_shouldReturnNull_whenMissing() {
        when(addressRepository.findByUserIdAndIsDefaultTrueAndDeletedFalse(10L))
                .thenReturn(Optional.empty());

        assertThat(addressService.getDefaultAddress(10L)).isNull();
    }

    @Test
    void updateAddress_shouldUpdateFields() {
        Address address = buildAddress(1L, 10L);
        when(addressRepository.findByIdAndUserIdAndDeletedFalse(1L, 10L)).thenReturn(Optional.of(address));
        when(addressRepository.save(address)).thenReturn(address);

        CreateAddressRequest request = new CreateAddressRequest(
                "新名字", null, null, null, null, "新地址", null);
        AddressDTO result = addressService.updateAddress(10L, 1L, request);

        assertThat(result.getName()).isEqualTo("新名字");
        assertThat(address.getDetail()).isEqualTo("新地址");
    }

    private Address buildAddress(Long id, Long userId) {
        return Address.builder()
                .id(id)
                .userId(userId)
                .name("张三")
                .phone("13800138000")
                .detail("测试地址")
                .isDefault(false)
                .deleted(false)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
