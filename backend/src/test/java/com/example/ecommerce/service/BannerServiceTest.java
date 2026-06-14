package com.example.ecommerce.service;

import com.example.ecommerce.domain.Banner;
import com.example.ecommerce.dto.request.CreateBannerRequest;
import com.example.ecommerce.dto.response.BannerDTO;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.BannerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BannerServiceTest {

    @Mock
    private BannerRepository bannerRepository;

    @InjectMocks
    private BannerService bannerService;

    @Test
    void getActiveBanners_shouldReturnEnabledBanners() {
        Banner banner = Banner.builder()
                .id(1L)
                .title("首页活动")
                .imageUrl("https://example.com/banner.jpg")
                .enabled(true)
                .sortOrder(1)
                .build();
        when(bannerRepository.findByEnabledTrueOrderBySortOrderAsc())
                .thenReturn(Collections.singletonList(banner));

        assertThat(bannerService.getActiveBanners()).hasSize(1);
    }

    @Test
    void getBanner_shouldThrow_whenNotFound() {
        when(bannerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bannerService.getBanner(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createBanner_shouldSaveBanner() {
        CreateBannerRequest request = new CreateBannerRequest(
                "新活动", "描述", "https://example.com/new.jpg", "/products", 2, true);
        when(bannerRepository.save(any(Banner.class))).thenAnswer(invocation -> {
            Banner banner = invocation.getArgument(0);
            banner.setId(2L);
            return banner;
        });

        BannerDTO result = bannerService.createBanner(request);

        assertThat(result.getTitle()).isEqualTo("新活动");
        verify(bannerRepository).save(any(Banner.class));
    }

    @Test
    void updateBanner_shouldUpdateFields() {
        Banner banner = Banner.builder()
                .id(1L)
                .title("旧标题")
                .imageUrl("https://example.com/old.jpg")
                .enabled(true)
                .sortOrder(0)
                .build();
        when(bannerRepository.findById(1L)).thenReturn(Optional.of(banner));
        when(bannerRepository.save(banner)).thenReturn(banner);

        CreateBannerRequest request = new CreateBannerRequest(
                "新标题", null, null, null, null, false);
        BannerDTO result = bannerService.updateBanner(1L, request);

        assertThat(result.getTitle()).isEqualTo("新标题");
        assertThat(banner.getEnabled()).isFalse();
    }

    @Test
    void deleteBanner_shouldRemoveBanner() {
        Banner banner = Banner.builder().id(1L).title("待删除").imageUrl("url").build();
        when(bannerRepository.findById(1L)).thenReturn(Optional.of(banner));

        bannerService.deleteBanner(1L);

        verify(bannerRepository).delete(banner);
    }
}
