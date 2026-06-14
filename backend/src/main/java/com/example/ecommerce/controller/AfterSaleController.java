package com.example.ecommerce.controller;

import com.example.ecommerce.common.SecurityUtils;
import com.example.ecommerce.dto.request.CreateAfterSaleRequest;
import com.example.ecommerce.dto.response.AfterSaleDTO;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.service.AfterSaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/after-sales")
@RequiredArgsConstructor
@Validated
@Tag(name = "AfterSale", description = "售后管理")
public class AfterSaleController {

    private final AfterSaleService afterSaleService;

    @GetMapping("/user")
    @Operation(summary = "获取用户售后列表")
    public ResponseEntity<ApiResponse<Page<AfterSaleDTO>>> getUserAfterSales(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = SecurityUtils.getUserId(authentication);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AfterSaleDTO> afterSales = afterSaleService.getUserAfterSales(userId, pageable);
        return ResponseEntity.ok(ApiResponse.success(afterSales));
    }

    @GetMapping("/admin")
    @Operation(summary = "管理员获取售后列表")
    public ResponseEntity<ApiResponse<Page<AfterSaleDTO>>> getAfterSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AfterSaleDTO> afterSales = afterSaleService.getAfterSalesByStatus(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(afterSales));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取售后详情")
    public ResponseEntity<ApiResponse<AfterSaleDTO>> getAfterSale(
            Authentication authentication,
            @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId(authentication);
        AfterSaleDTO afterSale = afterSaleService.getAfterSale(userId, id);
        return ResponseEntity.ok(ApiResponse.success(afterSale));
    }

    @PostMapping
    @Operation(summary = "创建售后申请")
    public ResponseEntity<ApiResponse<AfterSaleDTO>> createAfterSale(
            Authentication authentication,
            @Valid @RequestBody CreateAfterSaleRequest request) {
        Long userId = SecurityUtils.getUserId(authentication);
        AfterSaleDTO afterSale = afterSaleService.createAfterSale(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(afterSale));
    }

    @PutMapping("/admin/{id}")
    @Operation(summary = "管理员处理售后")
    public ResponseEntity<ApiResponse<AfterSaleDTO>> processAfterSale(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String reply) {
        AfterSaleDTO afterSale = afterSaleService.processAfterSale(id, status, reply);
        return ResponseEntity.ok(ApiResponse.success(afterSale));
    }
}
