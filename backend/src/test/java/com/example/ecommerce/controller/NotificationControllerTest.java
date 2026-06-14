package com.example.ecommerce.controller;

import com.example.ecommerce.dto.response.NotificationDTO;
import com.example.ecommerce.exception.GlobalExceptionHandler;
import com.example.ecommerce.service.JwtService;
import com.example.ecommerce.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private JwtService jwtService;

    @Test
    void list_shouldReturn200() throws Exception {
        when(notificationService.getNotifications(1L, org.springframework.data.domain.PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(Collections.singletonList(
                        NotificationDTO.builder().id(1L).title("支付成功").read(false).build())));

        mockMvc.perform(get("/api/v1/notifications")
                        .principal(new UsernamePasswordAuthenticationToken(1L, null, Collections.emptyList())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].title").value("支付成功"));
    }

    @Test
    void unreadCount_shouldReturn200() throws Exception {
        when(notificationService.getUnreadCount(1L)).thenReturn(2L);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .principal(new UsernamePasswordAuthenticationToken(1L, null, Collections.emptyList())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2));
    }

    @Test
    void markAllRead_shouldReturn200() throws Exception {
        when(notificationService.markAllAsRead(1L)).thenReturn(3);

        mockMvc.perform(put("/api/v1/notifications/read-all")
                        .principal(new UsernamePasswordAuthenticationToken(1L, null, Collections.emptyList())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(3));
    }
}
