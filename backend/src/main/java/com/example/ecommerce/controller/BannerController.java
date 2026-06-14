package com.example.ecommerce.controller;

import com.example.ecommerce.dto.request.CreateBannerRequest;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.BannerDTO;
import com.example.ecommerce.service.BannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/banners")
@RequiredArgsConstructor
@Validated
@Tag(name = "Banner", description = "轮播图管理")
public class BannerController {

    private final BannerService bannerService;

    @GetMapping
    @Operation(summary = "获取轮播图列表")
    public ResponseEntity<ApiResponse<List<BannerDTO>>> getBanners(@RequestParam(defaultValue = "false") boolean all) {
        List<BannerDTO> banners = all ? bannerService.getAllBanners() : bannerService.getActiveBanners();
        return ResponseEntity.ok(ApiResponse.success(banners));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取轮播图详情")
    public ResponseEntity<ApiResponse<BannerDTO>> getBanner(@PathVariable Long id) {
        BannerDTO banner = bannerService.getBanner(id);
        return ResponseEntity.ok(ApiResponse.success(banner));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "创建轮播图")
    public ResponseEntity<ApiResponse<BannerDTO>> createBanner(@Valid @RequestBody CreateBannerRequest request) {
        BannerDTO banner = bannerService.createBanner(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(banner));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新轮播图")
    public ResponseEntity<ApiResponse<BannerDTO>> updateBanner(
            @PathVariable Long id,
            @Valid @RequestBody CreateBannerRequest request) {
        BannerDTO banner = bannerService.updateBanner(id, request);
        return ResponseEntity.ok(ApiResponse.success(banner));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除轮播图")
    public ResponseEntity<ApiResponse<Void>> deleteBanner(@PathVariable Long id) {
        bannerService.deleteBanner(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
