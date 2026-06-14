package com.example.ecommerce.controller;

import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.GlobalExceptionHandler;
import com.example.ecommerce.service.JwtService;
import com.example.ecommerce.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PaymentController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private JwtService jwtService;

    @Test
    void paymentCallback_shouldReturnOrder() throws Exception {
        when(paymentService.handlePaymentCallback(any())).thenReturn(
                OrderDTO.builder().id("ORD001").status("PAID").build());

        mockMvc.perform(post("/api/v1/payments/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"transactionId\":\"WX123\",\"signature\":\"simulated-signature\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"));
    }

    @Test
    void wechatNotify_shouldReturnSuccessXml() throws Exception {
        when(paymentService.handleWechatNotify(any())).thenReturn(
                OrderDTO.builder().id("ORD001").status("PAID").build());
        when(paymentService.getWechatNotifySuccessResponse()).thenReturn(
                "<xml><return_code><![CDATA[SUCCESS]]></return_code></xml>");

        mockMvc.perform(post("/api/v1/payments/wechat/notify")
                        .contentType(MediaType.APPLICATION_XML)
                        .content("<xml><return_code>SUCCESS</return_code></xml>"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SUCCESS")));
    }

    @Test
    void wechatNotify_shouldReturnFailXml_onBusinessException() throws Exception {
        when(paymentService.handleWechatNotify(any()))
                .thenThrow(new BusinessException("签名校验失败"));
        when(paymentService.getWechatNotifyFailResponse("签名校验失败")).thenReturn(
                "<xml><return_code><![CDATA[FAIL]]></return_code></xml>");

        mockMvc.perform(post("/api/v1/payments/wechat/notify")
                        .contentType(MediaType.APPLICATION_XML)
                        .content("<xml></xml>"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FAIL")));
    }

    @Test
    void simulateWechatNotify_shouldReturnSuccessXml() throws Exception {
        when(paymentService.buildWechatSimulatedNotifyXml("WX123")).thenReturn("<xml/>");
        when(paymentService.handleWechatNotify("<xml/>")).thenReturn(
                OrderDTO.builder().id("ORD001").status("PAID").build());
        when(paymentService.getWechatNotifySuccessResponse()).thenReturn(
                "<xml><return_code><![CDATA[SUCCESS]]></return_code></xml>");

        mockMvc.perform(post("/api/v1/payments/wechat/simulate-notify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"transactionId\":\"WX123\",\"signature\":\"simulated-signature\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SUCCESS")));
    }
}
