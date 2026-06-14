package com.example.ecommerce.controller;

import com.example.ecommerce.common.SecurityUtils;
import com.example.ecommerce.dto.request.CreateAddressRequest;
import com.example.ecommerce.dto.response.AddressDTO;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@Validated
@Tag(name = "Address", description = "收货地址管理")
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    @Operation(summary = "获取用户地址列表")
    public ResponseEntity<ApiResponse<List<AddressDTO>>> getAddresses(Authentication authentication) {
        Long userId = SecurityUtils.getUserId(authentication);
        List<AddressDTO> addresses = addressService.getAddresses(userId);
        return ResponseEntity.ok(ApiResponse.success(addresses));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取单个地址")
    public ResponseEntity<ApiResponse<AddressDTO>> getAddress(Authentication authentication, @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId(authentication);
        AddressDTO address = addressService.getAddress(userId, id);
        return ResponseEntity.ok(ApiResponse.success(address));
    }

    @GetMapping("/default")
    @Operation(summary = "获取默认地址")
    public ResponseEntity<ApiResponse<AddressDTO>> getDefaultAddress(Authentication authentication) {
        Long userId = SecurityUtils.getUserId(authentication);
        AddressDTO address = addressService.getDefaultAddress(userId);
        return ResponseEntity.ok(ApiResponse.success(address));
    }

    @PostMapping
    @Operation(summary = "创建地址")
    public ResponseEntity<ApiResponse<AddressDTO>> createAddress(
            Authentication authentication,
            @Valid @RequestBody CreateAddressRequest request) {
        Long userId = SecurityUtils.getUserId(authentication);
        AddressDTO address = addressService.createAddress(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(address));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新地址")
    public ResponseEntity<ApiResponse<AddressDTO>> updateAddress(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody CreateAddressRequest request) {
        Long userId = SecurityUtils.getUserId(authentication);
        AddressDTO address = addressService.updateAddress(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success(address));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除地址")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(Authentication authentication, @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId(authentication);
        addressService.deleteAddress(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
