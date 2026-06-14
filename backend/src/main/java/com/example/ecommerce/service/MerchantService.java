package com.example.ecommerce.service;

import com.example.ecommerce.domain.Merchant;
import com.example.ecommerce.dto.request.MerchantRegisterRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.MerchantDTO;
import com.example.ecommerce.dto.response.MerchantStatsDTO;
import com.example.ecommerce.dto.response.UserDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.AfterSaleRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantService {

    private final MerchantRepository merchantRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final AfterSaleRepository afterSaleRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    public LoginResponse login(String email, String password) {
        Merchant merchant = merchantRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("Invalid email or password"));

        if (!passwordEncoder.matches(password, merchant.getPassword())) {
            throw new BusinessException("Invalid email or password");
        }

        if (!"APPROVED".equals(merchant.getStatus())) {
            throw new BusinessException("Merchant account not approved yet");
        }

        String token = jwtService.generateToken(merchant.getId(), merchant.getEmail(), "MERCHANT");
        log.info("Merchant logged in: {}", merchant.getEmail());
        return LoginResponse.builder()
                .token(token)
                .user(UserDTO.builder()
                        .id(merchant.getId())
                        .username(merchant.getName())
                        .email(merchant.getEmail())
                        .role("MERCHANT")
                        .createdAt(merchant.getCreatedAt().format(FORMATTER))
                        .build())
                .build();
    }

    public MerchantDTO getCurrentMerchant(Long merchantId) {
        return getMerchant(merchantId);
    }

    @Transactional(readOnly = true)
    public MerchantStatsDTO getMerchantStats(Long merchantId) {
        getMerchant(merchantId);
        BigDecimal revenue = orderItemRepository.sumRevenueByMerchantId(merchantId);
        if (revenue == null) {
            revenue = BigDecimal.ZERO;
        }
        return MerchantStatsDTO.builder()
                .productCount(productRepository.countByMerchantIdAndDeletedFalse(merchantId))
                .orderCount(orderItemRepository.countDistinctOrdersByMerchantId(merchantId))
                .totalRevenue(revenue)
                .pendingAfterSales(afterSaleRepository.countByMerchantIdAndStatus(merchantId, "PENDING"))
                .build();
    }

    @Transactional
    public MerchantDTO register(MerchantRegisterRequest request) {
        if (merchantRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email already exists");
        }

        Merchant merchant = Merchant.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .contactName(request.getContactName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .businessLicense(request.getBusinessLicense())
                .status("PENDING")
                .build();

        Merchant savedMerchant = merchantRepository.save(merchant);
        log.info("Merchant registered: {}", savedMerchant.getEmail());
        return toMerchantDTO(savedMerchant);
    }

    public Page<MerchantDTO> getMerchants(String status, Pageable pageable) {
        Page<Merchant> merchants;
        if (status != null) {
            merchants = merchantRepository.findByStatus(status, pageable);
        } else {
            merchants = merchantRepository.findAll(pageable);
        }
        return merchants.map(this::toMerchantDTO);
    }

    public MerchantDTO getMerchant(Long id) {
        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant", id));
        return toMerchantDTO(merchant);
    }

    @Transactional
    public MerchantDTO approveMerchant(Long id) {
        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant", id));
        merchant.setStatus("APPROVED");
        Merchant updated = merchantRepository.save(merchant);
        log.info("Merchant approved: {}", id);
        return toMerchantDTO(updated);
    }

    @Transactional
    public MerchantDTO rejectMerchant(Long id, String reason) {
        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant", id));
        merchant.setStatus("REJECTED");
        merchant.setRejectReason(reason);
        Merchant updated = merchantRepository.save(merchant);
        log.info("Merchant rejected: {}, reason: {}", id, reason);
        return toMerchantDTO(updated);
    }

    private MerchantDTO toMerchantDTO(Merchant merchant) {
        return MerchantDTO.builder()
                .id(merchant.getId())
                .name(merchant.getName())
                .email(merchant.getEmail())
                .contactName(merchant.getContactName())
                .phone(merchant.getPhone())
                .address(merchant.getAddress())
                .businessLicense(merchant.getBusinessLicense())
                .status(merchant.getStatus())
                .rejectReason(merchant.getRejectReason())
                .createdAt(merchant.getCreatedAt().format(FORMATTER))
                .build();
    }
}
