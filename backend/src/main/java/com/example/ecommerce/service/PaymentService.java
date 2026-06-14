package com.example.ecommerce.service;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.Payment;
import com.example.ecommerce.dto.request.ConfirmPaymentRequest;
import com.example.ecommerce.dto.request.PayOrderRequest;
import com.example.ecommerce.dto.request.PaymentCallbackRequest;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.dto.response.PaymentDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import com.example.ecommerce.service.payment.PaymentCreateResult;
import com.example.ecommerce.service.payment.PaymentGateway;
import com.example.ecommerce.service.payment.PaymentGatewayRegistry;
import com.example.ecommerce.service.payment.wechat.WechatPayApiClient;
import com.example.ecommerce.service.payment.wechat.WechatPayNotifyResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final PaymentGatewayRegistry paymentGatewayRegistry;
    private final WechatPayApiClient wechatPayApiClient;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final String ORDER_STATUS_PENDING = "PENDING";

    @Transactional
    public PaymentDTO initiatePayment(Long userId, String orderId, PayOrderRequest request) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!ORDER_STATUS_PENDING.equals(order.getStatus())) {
            throw new BusinessException("订单状态不支持支付");
        }

        paymentRepository.findByOrderIdAndStatus(orderId, Payment.STATUS_PENDING)
                .ifPresent(payment -> {
                    throw new BusinessException("已有进行中的支付，请先完成或等待过期");
                });

        String method = normalizePaymentMethod(request.getPaymentMethod());
        PaymentGateway gateway = paymentGatewayRegistry.getGateway(method);
        PaymentCreateResult gatewayResult = gateway.createPayment(orderId, userId, order.getTotalAmount());

        Payment payment = Payment.builder()
                .orderId(orderId)
                .userId(userId)
                .amount(order.getTotalAmount())
                .paymentMethod(method)
                .transactionId(gatewayResult.getTransactionId())
                .status(Payment.STATUS_PENDING)
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment initiated via {}: orderId={}, transactionId={}",
                method, orderId, gatewayResult.getTransactionId());
        return toPaymentDTO(saved, gatewayResult);
    }

    @Transactional
    public OrderDTO handleWechatNotify(String xmlBody) {
        WechatPayNotifyResult notify = wechatPayApiClient.parseNotify(xmlBody);
        if (!notify.isSuccess() || notify.getOutTradeNo() == null) {
            throw new BusinessException("微信支付通知失败");
        }
        Payment payment = paymentRepository.findByTransactionId(notify.getOutTradeNo())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", notify.getOutTradeNo()));
        return confirmPayment(payment.getUserId(), payment.getOrderId(),
                new ConfirmPaymentRequest(payment.getTransactionId()));
    }

    public String buildWechatSimulatedNotifyXml(String transactionId) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", transactionId));
        return wechatPayApiClient.buildSimulatedNotifyXml(transactionId, payment.getAmount());
    }

    @Transactional
    public OrderDTO handlePaymentCallback(PaymentCallbackRequest request) {
        if (!"simulated-signature".equals(request.getSignature())) {
            throw new BusinessException("签名校验失败");
        }
        Payment payment = paymentRepository.findByTransactionId(request.getTransactionId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", request.getTransactionId()));
        return confirmPayment(payment.getUserId(), payment.getOrderId(),
                new ConfirmPaymentRequest(payment.getTransactionId()));
    }

    @Transactional
    public OrderDTO confirmPayment(Long userId, String orderId, ConfirmPaymentRequest request) {
        Payment payment = paymentRepository.findByTransactionId(request.getTransactionId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", request.getTransactionId()));

        if (!orderId.equals(payment.getOrderId()) || !userId.equals(payment.getUserId())) {
            throw new BusinessException("支付信息与订单不匹配");
        }
        if (!Payment.STATUS_PENDING.equals(payment.getStatus())) {
            throw new BusinessException("支付已处理");
        }

        PaymentGateway gateway = paymentGatewayRegistry.getGateway(payment.getPaymentMethod());
        gateway.verifyPayment(payment.getTransactionId(), payment.getAmount());

        payment.setStatus(Payment.STATUS_SUCCESS);
        paymentRepository.save(payment);

        OrderDTO order = orderService.payOrder(userId, orderId);
        log.info("Payment confirmed: orderId={}, transactionId={}", orderId, payment.getTransactionId());
        return order;
    }

    public String getWechatNotifySuccessResponse() {
        return wechatPayApiClient.buildNotifySuccessResponse();
    }

    public String getWechatNotifyFailResponse(String message) {
        return wechatPayApiClient.buildNotifyFailResponse(message);
    }

    private String normalizePaymentMethod(String paymentMethod) {
        String method = paymentMethod.trim().toUpperCase(Locale.ROOT);
        paymentGatewayRegistry.getGateway(method);
        return method;
    }

    private PaymentDTO toPaymentDTO(Payment payment, PaymentCreateResult result) {
        return PaymentDTO.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .transactionId(payment.getTransactionId())
                .status(payment.getStatus())
                .paymentUrl(result.getPaymentUrl())
                .codeUrl(result.getCodeUrl())
                .createdAt(payment.getCreatedAt().format(FORMATTER))
                .build();
    }
}
