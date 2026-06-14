package com.example.ecommerce.controller;

import com.example.ecommerce.dto.request.ConfirmPaymentRequest;
import com.example.ecommerce.dto.request.CreateOrderRequest;
import com.example.ecommerce.dto.request.PayOrderRequest;
import com.example.ecommerce.dto.request.ShipOrderRequest;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.LogisticsDTO;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.dto.response.PaymentDTO;
import com.example.ecommerce.service.OrderExportService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Order API", description = "Order management")
public class OrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final OrderExportService orderExportService;

    @GetMapping
    @Operation(summary = "Get orders", description = "Get current user's orders")
    public ResponseEntity<ApiResponse<Page<OrderDTO>>> getOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status) {
        Long userId = (Long) authentication.getPrincipal();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<OrderDTO> orders = orderService.getOrders(userId, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all orders", description = "Admin lists orders with optional status filter")
    public ResponseEntity<ApiResponse<Page<OrderDTO>>> getAdminOrders(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<OrderDTO> orders = orderService.getAdminOrders(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/admin/export")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Export orders CSV", description = "Admin exports orders as CSV")
    public ResponseEntity<byte[]> exportAdminOrders(@RequestParam(required = false) String status) {
        byte[] csv = orderExportService.exportAdminOrders(status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=orders.csv")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(csv);
    }

    @GetMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get order by ID", description = "Admin gets any order detail")
    public ResponseEntity<ApiResponse<OrderDTO>> getAdminOrderById(@PathVariable String id) {
        OrderDTO order = orderService.getAdminOrderById(id);
        return ResponseEntity.ok(ApiResponse.success(order));
    }

    @GetMapping("/{id}/logistics")
    @Operation(summary = "Get logistics", description = "User queries order logistics traces")
    public ResponseEntity<ApiResponse<LogisticsDTO>> getLogistics(
            Authentication authentication,
            @PathVariable String id) {
        Long userId = (Long) authentication.getPrincipal();
        LogisticsDTO logistics = orderService.getLogistics(userId, id, false);
        return ResponseEntity.ok(ApiResponse.success(logistics));
    }

    @GetMapping("/admin/{id}/logistics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get logistics (admin)", description = "Admin queries order logistics traces")
    public ResponseEntity<ApiResponse<LogisticsDTO>> getAdminLogistics(@PathVariable String id) {
        LogisticsDTO logistics = orderService.getLogistics(null, id, true);
        return ResponseEntity.ok(ApiResponse.success(logistics));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order", description = "Get order by ID")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrderById(
            Authentication authentication,
            @PathVariable String id) {
        Long userId = (Long) authentication.getPrincipal();
        OrderDTO order = orderService.getOrderById(userId, id);
        return ResponseEntity.ok(ApiResponse.success(order));
    }

    @PostMapping
    @Operation(summary = "Create order", description = "Create order from cart")
    public ResponseEntity<ApiResponse<OrderDTO>> createOrder(
            Authentication authentication,
            @Valid @RequestBody CreateOrderRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        OrderDTO order = orderService.createOrder(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Order created", order));
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Initiate payment", description = "Create payment and return transaction info")
    public ResponseEntity<ApiResponse<PaymentDTO>> initiatePayment(
            Authentication authentication,
            @PathVariable String id,
            @Valid @RequestBody PayOrderRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        PaymentDTO payment = paymentService.initiatePayment(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Payment initiated", payment));
    }

    @PostMapping("/{id}/pay/confirm")
    @Operation(summary = "Confirm payment", description = "Confirm simulated gateway payment")
    public ResponseEntity<ApiResponse<OrderDTO>> confirmPayment(
            Authentication authentication,
            @PathVariable String id,
            @Valid @RequestBody ConfirmPaymentRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        OrderDTO order = paymentService.confirmPayment(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Order paid", order));
    }

    @PostMapping("/{id}/ship")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ship order", description = "Admin marks order as shipped")
    public ResponseEntity<ApiResponse<OrderDTO>> shipOrder(
            @PathVariable String id,
            @Valid @RequestBody ShipOrderRequest request) {
        OrderDTO order = orderService.shipOrder(id, request);
        return ResponseEntity.ok(ApiResponse.success("Order shipped", order));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel order", description = "Cancel pending order and restore stock")
    public ResponseEntity<ApiResponse<OrderDTO>> cancelOrder(
            Authentication authentication,
            @PathVariable String id) {
        Long userId = (Long) authentication.getPrincipal();
        OrderDTO order = orderService.cancelOrder(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Order cancelled", order));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm order", description = "User confirms receipt for shipped order")
    public ResponseEntity<ApiResponse<OrderDTO>> confirmOrder(
            Authentication authentication,
            @PathVariable String id) {
        Long userId = (Long) authentication.getPrincipal();
        OrderDTO order = orderService.confirmOrder(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Order completed", order));
    }
}