package com.example.ecommerce.service;

import com.example.ecommerce.dto.response.AdminStatsDTO;
import com.example.ecommerce.repository.AfterSaleRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AfterSaleRepository afterSaleRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @InjectMocks
    private AdminService adminService;

    @Test
    void getStats_shouldAggregateCounts() {
        ReflectionTestUtils.setField(adminService, "lowStockThreshold", 10);
        when(userRepository.countByDeletedFalseAndRole("USER")).thenReturn(10L);
        when(productRepository.countByDeletedFalse()).thenReturn(20L);
        when(orderRepository.count()).thenReturn(30L);
        when(orderRepository.sumPaidRevenue()).thenReturn(new BigDecimal("999.50"));
        when(afterSaleRepository.countByStatus("PENDING")).thenReturn(2L);
        when(merchantRepository.countByStatus("PENDING")).thenReturn(1L);
        when(orderRepository.countByStatus("PENDING")).thenReturn(5L);
        when(orderRepository.countByStatus("PAID")).thenReturn(4L);
        when(orderRepository.countByStatus("SHIPPED")).thenReturn(3L);
        when(orderRepository.countByStatus("COMPLETED")).thenReturn(2L);
        when(orderRepository.countByStatus("CANCELLED")).thenReturn(1L);
        when(productRepository.countByDeletedFalseAndStockLessThanEqual(10)).thenReturn(3L);
        when(productRepository.findByDeletedFalseAndStockLessThanEqual(eq(10), any()))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        AdminStatsDTO stats = adminService.getStats();

        assertThat(stats.getTotalUsers()).isEqualTo(10L);
        assertThat(stats.getTotalProducts()).isEqualTo(20L);
        assertThat(stats.getTotalOrders()).isEqualTo(30L);
        assertThat(stats.getTotalRevenue()).isEqualByComparingTo("999.50");
        assertThat(stats.getPendingAfterSales()).isEqualTo(2L);
        assertThat(stats.getOrdersByStatus().get("PAID")).isEqualTo(4L);
        assertThat(stats.getLowStockProducts()).isEqualTo(3L);
    }
}
