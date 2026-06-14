package com.example.ecommerce.service;

import com.example.ecommerce.domain.Merchant;
import com.example.ecommerce.dto.request.MerchantRegisterRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.MerchantDTO;
import com.example.ecommerce.dto.response.MerchantStatsDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.AfterSaleRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantServiceTest {

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private AfterSaleRepository afterSaleRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private MerchantService merchantService;

    @Test
    void register_shouldCreatePendingMerchant() {
        MerchantRegisterRequest request = new MerchantRegisterRequest(
                "测试店", "shop@example.com", "pass123", "张三", "13800138000", "北京", "LIC001");
        when(merchantRepository.existsByEmail("shop@example.com")).thenReturn(false);
        when(passwordEncoder.encode("pass123")).thenReturn("encoded");
        when(merchantRepository.save(any(Merchant.class))).thenAnswer(invocation -> {
            Merchant merchant = invocation.getArgument(0);
            merchant.setId(1L);
            merchant.setCreatedAt(LocalDateTime.now());
            return merchant;
        });

        MerchantDTO result = merchantService.register(request);

        assertThat(result.getStatus()).isEqualTo("PENDING");
        assertThat(result.getEmail()).isEqualTo("shop@example.com");
        verify(merchantRepository).save(any(Merchant.class));
    }

    @Test
    void register_shouldThrow_whenEmailExists() {
        when(merchantRepository.existsByEmail("shop@example.com")).thenReturn(true);

        MerchantRegisterRequest request = new MerchantRegisterRequest(
                "测试店", "shop@example.com", "pass123", "张三", "13800138000", "北京", "LIC001");

        assertThatThrownBy(() -> merchantService.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Email already exists");
    }

    @Test
    void approveMerchant_shouldSetApproved() {
        Merchant merchant = Merchant.builder()
                .id(1L)
                .name("测试店")
                .email("shop@example.com")
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant));
        when(merchantRepository.save(merchant)).thenReturn(merchant);

        MerchantDTO result = merchantService.approveMerchant(1L);

        assertThat(result.getStatus()).isEqualTo("APPROVED");
    }

    @Test
    void login_shouldReturnToken_whenApproved() {
        Merchant merchant = Merchant.builder()
                .id(1L)
                .name("测试店")
                .email("shop@example.com")
                .password("encoded")
                .status("APPROVED")
                .createdAt(LocalDateTime.now())
                .build();
        when(merchantRepository.findByEmail("shop@example.com")).thenReturn(Optional.of(merchant));
        when(passwordEncoder.matches("pass123", "encoded")).thenReturn(true);
        when(jwtService.generateToken(1L, "shop@example.com", "MERCHANT")).thenReturn("token");

        LoginResponse response = merchantService.login("shop@example.com", "pass123");

        assertThat(response.getToken()).isEqualTo("token");
        assertThat(response.getUser().getRole()).isEqualTo("MERCHANT");
    }

    @Test
    void login_shouldThrow_whenNotApproved() {
        Merchant merchant = Merchant.builder()
                .id(1L)
                .email("shop@example.com")
                .password("encoded")
                .status("PENDING")
                .build();
        when(merchantRepository.findByEmail("shop@example.com")).thenReturn(Optional.of(merchant));
        when(passwordEncoder.matches("pass123", "encoded")).thenReturn(true);

        assertThatThrownBy(() -> merchantService.login("shop@example.com", "pass123"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Merchant account not approved yet");
    }

    @Test
    void getMerchant_shouldThrow_whenNotFound() {
        when(merchantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> merchantService.getMerchant(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rejectMerchant_shouldSetRejected() {
        Merchant merchant = Merchant.builder()
                .id(1L)
                .name("测试店")
                .email("shop@example.com")
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant));
        when(merchantRepository.save(merchant)).thenReturn(merchant);

        MerchantDTO result = merchantService.rejectMerchant(1L, "资料不全");

        assertThat(result.getStatus()).isEqualTo("REJECTED");
        assertThat(result.getRejectReason()).isEqualTo("资料不全");
    }

    @Test
    void getMerchants_shouldReturnPage() {
        Merchant merchant = Merchant.builder()
                .id(1L)
                .name("测试店")
                .email("shop@example.com")
                .status("APPROVED")
                .createdAt(LocalDateTime.now())
                .build();
        when(merchantRepository.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(merchant)));

        assertThat(merchantService.getMerchants(null, PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    @Test
    void getCurrentMerchant_shouldReturnMerchant() {
        Merchant merchant = Merchant.builder()
                .id(1L)
                .name("测试店")
                .email("shop@example.com")
                .status("APPROVED")
                .createdAt(LocalDateTime.now())
                .build();
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant));

        MerchantDTO result = merchantService.getCurrentMerchant(1L);

        assertThat(result.getName()).isEqualTo("测试店");
    }

    @Test
    void getMerchantStats_shouldAggregateCounts() {
        Merchant merchant = Merchant.builder()
                .id(9L)
                .name("测试店")
                .email("shop@example.com")
                .status("APPROVED")
                .createdAt(LocalDateTime.now())
                .build();
        when(merchantRepository.findById(9L)).thenReturn(Optional.of(merchant));
        when(productRepository.countByMerchantIdAndDeletedFalse(9L)).thenReturn(5L);
        when(orderItemRepository.countDistinctOrdersByMerchantId(9L)).thenReturn(10L);
        when(orderItemRepository.sumRevenueByMerchantId(9L)).thenReturn(new BigDecimal("1000.00"));
        when(afterSaleRepository.countByMerchantIdAndStatus(9L, "PENDING")).thenReturn(2L);

        MerchantStatsDTO stats = merchantService.getMerchantStats(9L);

        assertThat(stats.getProductCount()).isEqualTo(5L);
        assertThat(stats.getOrderCount()).isEqualTo(10L);
        assertThat(stats.getTotalRevenue()).isEqualByComparingTo("1000.00");
        assertThat(stats.getPendingAfterSales()).isEqualTo(2L);
    }
}
