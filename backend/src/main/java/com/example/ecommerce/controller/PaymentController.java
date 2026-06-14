package com.example.ecommerce.controller;

import com.example.ecommerce.dto.request.PaymentCallbackRequest;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Callback", description = "Third-party payment webhook")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/callback")
    @Operation(summary = "Generic payment callback", description = "Simulated third-party payment notification")
    public ResponseEntity<ApiResponse<OrderDTO>> paymentCallback(
            @Valid @RequestBody PaymentCallbackRequest request) {
        OrderDTO order = paymentService.handlePaymentCallback(request);
        return ResponseEntity.ok(ApiResponse.success("Payment confirmed", order));
    }

    @PostMapping(value = "/wechat/notify", consumes = MediaType.APPLICATION_XML_VALUE,
            produces = MediaType.APPLICATION_XML_VALUE)
    @Operation(summary = "WeChat pay notify", description = "WeChat Pay XML notification callback")
    public ResponseEntity<String> wechatNotify(@RequestBody String xmlBody) {
        try {
            paymentService.handleWechatNotify(xmlBody);
            return ResponseEntity.ok(paymentService.getWechatNotifySuccessResponse());
        }
        catch (BusinessException ex) {
            return ResponseEntity.ok(paymentService.getWechatNotifyFailResponse(ex.getMessage()));
        }
    }

    @PostMapping(value = "/wechat/simulate-notify", produces = MediaType.APPLICATION_XML_VALUE)
    @Operation(summary = "Simulate WeChat notify", description = "Dev helper to post simulated WeChat XML notify")
    public ResponseEntity<String> simulateWechatNotify(@RequestBody PaymentCallbackRequest request) {
        String xml = paymentService.buildWechatSimulatedNotifyXml(request.getTransactionId());
        paymentService.handleWechatNotify(xml);
        return ResponseEntity.ok(paymentService.getWechatNotifySuccessResponse());
    }
}
