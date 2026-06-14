package com.example.ecommerce.config;

import com.example.ecommerce.domain.Banner;
import com.example.ecommerce.domain.Coupon;
import com.example.ecommerce.domain.Merchant;
import com.example.ecommerce.domain.User;
import com.example.ecommerce.repository.BannerRepository;
import com.example.ecommerce.repository.CouponRepository;
import com.example.ecommerce.repository.MerchantRepository;
import com.example.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BannerRepository bannerRepository;
    private final CouponRepository couponRepository;
    private final MerchantRepository merchantRepository;
    private final DemoCatalogSeeder demoCatalogSeeder;
    private final DemoOrderSeeder demoOrderSeeder;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedAdminUser();
        seedMerchantUser();
        seedDemoData();
    }

    private void seedAdminUser() {
        if (!userRepository.existsByEmail("admin@example.com")) {
            User admin = User.builder()
                    .username("admin")
                    .email("admin@example.com")
                    .password(passwordEncoder.encode("admin123"))
                    .role("ADMIN")
                    .build();
            userRepository.save(admin);
            log.info("Seeded admin user: admin@example.com / admin123");
        }

        if (!userRepository.existsByEmail("user@example.com")) {
            User user = User.builder()
                    .username("testuser")
                    .email("user@example.com")
                    .password(passwordEncoder.encode("user123"))
                    .role("USER")
                    .build();
            userRepository.save(user);
            log.info("Seeded test user: user@example.com / user123");
        }
    }

    private void seedMerchantUser() {
        if (!merchantRepository.existsByEmail("merchant@example.com")) {
            Merchant merchant = Merchant.builder()
                    .name("示例数码店")
                    .email("merchant@example.com")
                    .password(passwordEncoder.encode("merchant123"))
                    .contactName("张老板")
                    .phone("13900139000")
                    .address("北京市海淀区中关村大街1号")
                    .businessLicense("91110000MA00123456")
                    .status("APPROVED")
                    .build();
            merchantRepository.save(merchant);
            log.info("Seeded merchant: merchant@example.com / merchant123");
        }
    }

    private void seedDemoData() {
        demoCatalogSeeder.seedIfEmpty();
        demoOrderSeeder.seedIfEmpty();
        seedBanners();
        seedCoupons();
    }

    private void seedBanners() {
        if (bannerRepository.count() > 0) {
            return;
        }
        bannerRepository.save(Banner.builder()
                .title("新品上市")
                .description("蓝牙耳机限时特惠")
                .imageUrl("/demo/banners/banner-1.jpg")
                .linkUrl("/products")
                .sortOrder(1)
                .enabled(true)
                .build());
        bannerRepository.save(Banner.builder()
                .title("夏季大促")
                .description("全场满199减30")
                .imageUrl("/demo/banners/banner-2.jpg")
                .linkUrl("/coupons")
                .sortOrder(2)
                .enabled(true)
                .build());
        log.info("Seeded demo banners");
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        couponRepository.save(Coupon.builder()
                .name("新用户满减券")
                .description("满200减30")
                .discountType("FIXED")
                .discountValue(new BigDecimal("30.00"))
                .minAmount(new BigDecimal("200.00"))
                .startTime(now.minusDays(1))
                .endTime(now.plusMonths(3))
                .totalQuantity(1000)
                .usedQuantity(0)
                .perUserLimit(1)
                .enabled(true)
                .build());
        couponRepository.save(Coupon.builder()
                .name("全场9折券")
                .description("无门槛9折优惠")
                .discountType("PERCENT")
                .discountValue(new BigDecimal("10.00"))
                .minAmount(BigDecimal.ZERO)
                .startTime(now.minusDays(1))
                .endTime(now.plusMonths(1))
                .totalQuantity(500)
                .usedQuantity(0)
                .perUserLimit(2)
                .enabled(true)
                .build());
        log.info("Seeded demo coupons");
    }
}
