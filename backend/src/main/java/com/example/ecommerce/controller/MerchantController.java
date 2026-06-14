package com.example.ecommerce.controller;

import com.example.ecommerce.common.SecurityUtils;
import com.example.ecommerce.dto.request.CreateProductRequest;
import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.MerchantRegisterRequest;
import com.example.ecommerce.dto.request.UpdateProductRequest;
import com.example.ecommerce.dto.response.AfterSaleDTO;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.MerchantDTO;
import com.example.ecommerce.dto.response.MerchantStatsDTO;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.dto.response.ProductDTO;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.AfterSaleService;
import com.example.ecommerce.service.MerchantService;
import com.example.ecommerce.service.OrderExportService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/merchants")
@RequiredArgsConstructor
@Validated
@Tag(name = "Merchant", description = "商家管理")
public class MerchantController {

    private final MerchantService merchantService;
    private final ProductService productService;
    private final OrderService orderService;
    private final AfterSaleService afterSaleService;
    private final OrderExportService orderExportService;

    @PostMapping("/register")
    @Operation(summary = "商家注册")
    public ResponseEntity<ApiResponse<MerchantDTO>> register(@Valid @RequestBody MerchantRegisterRequest request) {
        MerchantDTO merchant = merchantService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(merchant));
    }

    @PostMapping("/login")
    @Operation(summary = "商家登录")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = merchantService.login(request.getEmail(), request.getPassword());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前商家信息")
    public ResponseEntity<ApiResponse<MerchantDTO>> getCurrentMerchant(Authentication authentication) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        MerchantDTO merchant = merchantService.getCurrentMerchant(merchantId);
        return ResponseEntity.ok(ApiResponse.success(merchant));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家数据概览")
    public ResponseEntity<ApiResponse<MerchantStatsDTO>> getMerchantStats(Authentication authentication) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        MerchantStatsDTO stats = merchantService.getMerchantStats(merchantId);
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家获取相关订单列表")
    public ResponseEntity<ApiResponse<Page<OrderDTO>>> getMerchantOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<OrderDTO> orders = orderService.getMerchantOrders(merchantId, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/orders/export")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "Export merchant orders CSV", description = "Merchant exports shop orders as CSV")
    public ResponseEntity<byte[]> exportMerchantOrders(
            Authentication authentication,
            @RequestParam(required = false) String status) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        byte[] csv = orderExportService.exportMerchantOrders(merchantId, status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=merchant-orders.csv")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(csv);
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "Merchant order detail")
    public ResponseEntity<ApiResponse<OrderDTO>> getMerchantOrder(
            Authentication authentication,
            @PathVariable String id) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        OrderDTO order = orderService.getMerchantOrderById(merchantId, id);
        return ResponseEntity.ok(ApiResponse.success(order));
    }

    @GetMapping("/orders/{id}/logistics")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "Merchant order logistics")
    public ResponseEntity<ApiResponse<com.example.ecommerce.dto.response.LogisticsDTO>> getMerchantLogistics(
            Authentication authentication,
            @PathVariable String id) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        return ResponseEntity.ok(ApiResponse.success(orderService.getMerchantLogistics(merchantId, id)));
    }

    @PostMapping("/orders/{id}/ship")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "Merchant ship order")
    public ResponseEntity<ApiResponse<OrderDTO>> shipMerchantOrder(
            Authentication authentication,
            @PathVariable String id,
            @Valid @RequestBody com.example.ecommerce.dto.request.ShipOrderRequest request) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        OrderDTO order = orderService.shipOrderByMerchant(merchantId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Order shipped", order));
    }

    @GetMapping("/products")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家获取自己的商品列表")
    public ResponseEntity<ApiResponse<Page<ProductDTO>>> getMyProducts(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ProductDTO> products = productService.getProductsByMerchant(merchantId, pageable);
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @PostMapping("/products")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家创建商品")
    public ResponseEntity<ApiResponse<ProductDTO>> createMyProduct(
            Authentication authentication,
            @Valid @RequestBody CreateProductRequest request) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        ProductDTO product = productService.createProductForMerchant(merchantId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Product created", product));
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家更新商品")
    public ResponseEntity<ApiResponse<ProductDTO>> updateMyProduct(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        ProductDTO product = productService.updateProductForMerchant(merchantId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Product updated", product));
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家删除商品")
    public ResponseEntity<ApiResponse<Void>> deleteMyProduct(
            Authentication authentication,
            @PathVariable Long id) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        productService.deleteProductForMerchant(merchantId, id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }

    @GetMapping("/after-sales")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家获取店铺售后列表")
    public ResponseEntity<ApiResponse<Page<AfterSaleDTO>>> getMerchantAfterSales(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AfterSaleDTO> afterSales = afterSaleService.getMerchantAfterSales(merchantId, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(afterSales));
    }

    @PutMapping("/after-sales/{id}")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家处理售后")
    public ResponseEntity<ApiResponse<AfterSaleDTO>> processMerchantAfterSale(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String reply) {
        Long merchantId = SecurityUtils.getUserId(authentication);
        AfterSaleDTO afterSale = afterSaleService.processAfterSaleByMerchant(merchantId, id, status, reply);
        return ResponseEntity.ok(ApiResponse.success(afterSale));
    }

    @GetMapping("/admin")
    @Operation(summary = "管理员获取商家列表")
    public ResponseEntity<ApiResponse<Page<MerchantDTO>>> getMerchants(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<MerchantDTO> merchants = merchantService.getMerchants(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(merchants));
    }

    @GetMapping("/admin/{id}")
    @Operation(summary = "管理员获取商家详情")
    public ResponseEntity<ApiResponse<MerchantDTO>> getMerchant(@PathVariable Long id) {
        MerchantDTO merchant = merchantService.getMerchant(id);
        return ResponseEntity.ok(ApiResponse.success(merchant));
    }

    @PutMapping("/admin/{id}/approve")
    @Operation(summary = "管理员审核通过商家")
    public ResponseEntity<ApiResponse<MerchantDTO>> approveMerchant(@PathVariable Long id) {
        MerchantDTO merchant = merchantService.approveMerchant(id);
        return ResponseEntity.ok(ApiResponse.success(merchant));
    }

    @PutMapping("/admin/{id}/reject")
    @Operation(summary = "管理员拒绝商家入驻")
    public ResponseEntity<ApiResponse<MerchantDTO>> rejectMerchant(@PathVariable Long id, @RequestParam String reason) {
        MerchantDTO merchant = merchantService.rejectMerchant(id, reason);
        return ResponseEntity.ok(ApiResponse.success(merchant));
    }
}
