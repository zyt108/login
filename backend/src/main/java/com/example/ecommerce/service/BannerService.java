package com.example.ecommerce.service;

import com.example.ecommerce.domain.Banner;
import com.example.ecommerce.dto.request.CreateBannerRequest;
import com.example.ecommerce.dto.response.BannerDTO;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.BannerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BannerService {

    private final BannerRepository bannerRepository;

    public List<BannerDTO> getActiveBanners() {
        return bannerRepository.findByEnabledTrueOrderBySortOrderAsc().stream()
                .map(this::toBannerDTO)
                .collect(Collectors.toList());
    }

    public List<BannerDTO> getAllBanners() {
        return bannerRepository.findAll().stream()
                .map(this::toBannerDTO)
                .collect(Collectors.toList());
    }

    public BannerDTO getBanner(Long id) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner", id));
        return toBannerDTO(banner);
    }

    @Transactional
    public BannerDTO createBanner(CreateBannerRequest request) {
        Banner banner = Banner.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .linkUrl(request.getLinkUrl())
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0)
                .enabled(request.getEnabled() != null ? request.getEnabled() : true)
                .build();

        Banner saved = bannerRepository.save(banner);
        log.info("Banner created: {}", saved.getId());
        return toBannerDTO(saved);
    }

    @Transactional
    public BannerDTO updateBanner(Long id, CreateBannerRequest request) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner", id));

        if (request.getTitle() != null) {
            banner.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            banner.setDescription(request.getDescription());
        }
        if (request.getImageUrl() != null) {
            banner.setImageUrl(request.getImageUrl());
        }
        if (request.getLinkUrl() != null) {
            banner.setLinkUrl(request.getLinkUrl());
        }
        if (request.getSortOrder() != null) {
            banner.setSortOrder(request.getSortOrder());
        }
        if (request.getEnabled() != null) {
            banner.setEnabled(request.getEnabled());
        }

        Banner updated = bannerRepository.save(banner);
        log.info("Banner updated: {}", id);
        return toBannerDTO(updated);
    }

    @Transactional
    public void deleteBanner(Long id) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner", id));
        bannerRepository.delete(banner);
        log.info("Banner deleted: {}", id);
    }

    private BannerDTO toBannerDTO(Banner banner) {
        return BannerDTO.builder()
                .id(banner.getId())
                .title(banner.getTitle())
                .description(banner.getDescription())
                .imageUrl(banner.getImageUrl())
                .linkUrl(banner.getLinkUrl())
                .sortOrder(banner.getSortOrder())
                .enabled(banner.getEnabled())
                .build();
    }
}
