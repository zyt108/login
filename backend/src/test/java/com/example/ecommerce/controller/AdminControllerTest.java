package com.example.ecommerce.controller;

import com.example.ecommerce.dto.response.AdminStatsDTO;
import com.example.ecommerce.exception.GlobalExceptionHandler;
import com.example.ecommerce.service.AdminService;
import com.example.ecommerce.service.AdminUserService;
import com.example.ecommerce.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminService adminService;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private JwtService jwtService;

    @Test
    void getStats_shouldReturn200() throws Exception {
        when(adminService.getStats()).thenReturn(AdminStatsDTO.builder()
                .totalUsers(10)
                .totalProducts(20)
                .totalOrders(30)
                .totalRevenue(new BigDecimal("100.00"))
                .pendingAfterSales(2)
                .pendingMerchants(1)
                .ordersByStatus(Collections.singletonMap("PAID", 5L))
                .build());

        mockMvc.perform(get("/api/v1/admin/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").value(10));
    }
}
