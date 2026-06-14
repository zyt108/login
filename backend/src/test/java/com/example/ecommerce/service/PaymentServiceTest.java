package com.example.ecommerce.service;

import com.example.ecommerce.domain.Order;
import com.example.ecommerce.domain.Payment;
import com.example.ecommerce.dto.request.ConfirmPaymentRequest;
import com.example.ecommerce.dto.request.PayOrderRequest;
import com.example.ecommerce.dto.request.PaymentCallbackRequest;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.dto.response.PaymentDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import com.example.ecommerce.service.payment.PaymentCreateResult;
import com.example.ecommerce.service.payment.PaymentGateway;
import com.example.ecommerce.service.payment.PaymentGatewayRegistry;
import com.example.ecommerce.service.payment.wechat.WechatPayApiClient;
import com.example.ecommerce.service.payment.wechat.WechatPayNotifyResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private PaymentGatewayRegistry paymentGatewayRegistry;

    @Mock
    private WechatPayApiClient wechatPayApiClient;

    @Mock
    private PaymentGateway paymentGateway;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void initiatePayment_shouldCreatePendingPayment() {
        Order order = buildOrder("ORD001", "PENDING");
        when(orderRepository.findByIdAndUserId("ORD001", 1L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderIdAndStatus("ORD001", Payment.STATUS_PENDING)).thenReturn(Optional.empty());
        when(paymentGatewayRegistry.getGateway("WECHAT")).thenReturn(paymentGateway);
        when(paymentGateway.createPayment("ORD001", 1L, order.getTotalAmount()))
                .thenReturn(PaymentCreateResult.builder()
                        .transactionId("WX123456")
                        .paymentUrl("weixin://wxpay/bizpayurl?pr=SIM_WX123456")
                        .codeUrl("weixin://wxpay/bizpayurl?pr=SIM_WX123456")
                        .amount(order.getTotalAmount())
                        .build());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(1L);
            payment.setCreatedAt(LocalDateTime.now());
            return payment;
        });

        PaymentDTO result = paymentService.initiatePayment(1L, "ORD001", new PayOrderRequest("WECHAT"));

        assertThat(result.getStatus()).isEqualTo(Payment.STATUS_PENDING);
        assertThat(result.getPaymentMethod()).isEqualTo("WECHAT");
        assertThat(result.getTransactionId()).isEqualTo("WX123456");
        assertThat(result.getCodeUrl()).contains("weixin://");
    }

    @Test
    void handleWechatNotify_shouldConfirmPayment() {
        Payment payment = Payment.builder()
                .id(1L)
                .orderId("ORD001")
                .userId(1L)
                .amount(new BigDecimal("99.00"))
                .paymentMethod("WECHAT")
                .transactionId("WX123456")
                .status(Payment.STATUS_PENDING)
                .build();
        when(wechatPayApiClient.parseNotify("<xml/>")).thenReturn(WechatPayNotifyResult.builder()
                .success(true)
                .outTradeNo("WX123456")
                .amount(new BigDecimal("99.00"))
                .build());
        when(paymentRepository.findByTransactionId("WX123456")).thenReturn(Optional.of(payment));
        when(paymentGatewayRegistry.getGateway("WECHAT")).thenReturn(paymentGateway);
        when(orderService.payOrder(1L, "ORD001")).thenReturn(OrderDTO.builder().id("ORD001").status("PAID").build());

        OrderDTO result = paymentService.handleWechatNotify("<xml/>");

        assertThat(result.getStatus()).isEqualTo("PAID");
    }

    @Test
    void buildWechatSimulatedNotifyXml_shouldDelegateToClient() {
        Payment payment = Payment.builder()
                .transactionId("WX123456")
                .amount(new BigDecimal("50.00"))
                .build();
        when(paymentRepository.findByTransactionId("WX123456")).thenReturn(Optional.of(payment));
        when(wechatPayApiClient.buildSimulatedNotifyXml("WX123456", payment.getAmount()))
                .thenReturn("<xml>simulated</xml>");

        String xml = paymentService.buildWechatSimulatedNotifyXml("WX123456");

        assertThat(xml).contains("simulated");
    }

    @Test
    void getWechatNotifyResponses_shouldDelegateToClient() {
        when(wechatPayApiClient.buildNotifySuccessResponse()).thenReturn("<xml>SUCCESS</xml>");
        when(wechatPayApiClient.buildNotifyFailResponse("err")).thenReturn("<xml>FAIL</xml>");

        assertThat(paymentService.getWechatNotifySuccessResponse()).contains("SUCCESS");
        assertThat(paymentService.getWechatNotifyFailResponse("err")).contains("FAIL");
    }

    @Test
    void handleWechatNotify_shouldThrow_whenNotifyFailed() {
        when(wechatPayApiClient.parseNotify("<xml/>")).thenReturn(WechatPayNotifyResult.builder()
                .success(false)
                .build());

        assertThatThrownBy(() -> paymentService.handleWechatNotify("<xml/>"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("微信支付通知失败");
    }

    @Test
    void initiatePayment_shouldThrow_whenUnsupportedMethod() {
        Order order = buildOrder("ORD001", "PENDING");
        when(orderRepository.findByIdAndUserId("ORD001", 1L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderIdAndStatus("ORD001", Payment.STATUS_PENDING)).thenReturn(Optional.empty());
        when(paymentGatewayRegistry.getGateway("CARD"))
                .thenThrow(new BusinessException("不支持的支付方式"));

        assertThatThrownBy(() -> paymentService.initiatePayment(1L, "ORD001", new PayOrderRequest("CARD")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不支持的支付方式");
    }

    @Test
    void handlePaymentCallback_shouldConfirmPayment() {
        Payment payment = Payment.builder()
                .id(1L)
                .orderId("ORD001")
                .userId(1L)
                .amount(new BigDecimal("99.00"))
                .paymentMethod("WECHAT")
                .transactionId("WX123456")
                .status(Payment.STATUS_PENDING)
                .build();
        when(paymentRepository.findByTransactionId("WX123456")).thenReturn(Optional.of(payment));
        when(paymentGatewayRegistry.getGateway("WECHAT")).thenReturn(paymentGateway);
        when(orderService.payOrder(1L, "ORD001")).thenReturn(OrderDTO.builder().id("ORD001").status("PAID").build());

        OrderDTO result = paymentService.handlePaymentCallback(
                new PaymentCallbackRequest("WX123456", "simulated-signature"));

        assertThat(result.getStatus()).isEqualTo("PAID");
    }

    @Test
    void confirmPayment_shouldMarkPaid() {
        Payment payment = Payment.builder()
                .id(1L)
                .orderId("ORD001")
                .userId(1L)
                .amount(new BigDecimal("99.00"))
                .paymentMethod("ALIPAY")
                .transactionId("ALI123456")
                .status(Payment.STATUS_PENDING)
                .build();
        when(paymentRepository.findByTransactionId("ALI123456")).thenReturn(Optional.of(payment));
        when(paymentGatewayRegistry.getGateway("ALIPAY")).thenReturn(paymentGateway);
        when(orderService.payOrder(1L, "ORD001")).thenReturn(OrderDTO.builder().id("ORD001").status("PAID").build());

        OrderDTO result = paymentService.confirmPayment(1L, "ORD001", new ConfirmPaymentRequest("ALI123456"));

        assertThat(result.getStatus()).isEqualTo("PAID");
        assertThat(payment.getStatus()).isEqualTo(Payment.STATUS_SUCCESS);
        verify(paymentGateway).verifyPayment("ALI123456", payment.getAmount());
        verify(paymentRepository).save(payment);
    }

    private Order buildOrder(String id, String status) {
        return Order.builder()
                .id(id)
                .userId(1L)
                .status(status)
                .totalAmount(new BigDecimal("99.00"))
                .address("北京")
                .phone("13800138000")
                .createdAt(LocalDateTime.now())
                .build();
    }
}
