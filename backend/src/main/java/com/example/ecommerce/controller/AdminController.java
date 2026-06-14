package com.example.ecommerce.controller;



import com.example.ecommerce.dto.response.AdminStatsDTO;

import com.example.ecommerce.dto.response.ApiResponse;

import com.example.ecommerce.dto.response.UserDTO;

import com.example.ecommerce.service.AdminService;

import com.example.ecommerce.service.AdminUserService;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;

import org.springframework.data.domain.PageRequest;

import org.springframework.data.domain.Pageable;

import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.PutMapping;

import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.bind.annotation.RestController;



@RestController

@RequestMapping("/api/v1/admin")

@RequiredArgsConstructor

@Tag(name = "Admin", description = "Admin dashboard")

public class AdminController {



    private final AdminService adminService;

    private final AdminUserService adminUserService;



    @GetMapping("/stats")

    @Operation(summary = "Dashboard stats", description = "Get platform overview statistics")

    public ResponseEntity<ApiResponse<AdminStatsDTO>> getStats() {

        AdminStatsDTO stats = adminService.getStats();

        return ResponseEntity.ok(ApiResponse.success(stats));

    }



    @GetMapping("/users")

    @Operation(summary = "List users", description = "Admin lists users with optional role filter")

    public ResponseEntity<ApiResponse<Page<UserDTO>>> listUsers(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size,

            @RequestParam(required = false) String role) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<UserDTO> users = adminUserService.listUsers(role, pageable);

        return ResponseEntity.ok(ApiResponse.success(users));

    }



    @PutMapping("/users/{id}/disable")

    @Operation(summary = "Disable user")

    public ResponseEntity<ApiResponse<UserDTO>> disableUser(@PathVariable Long id) {

        UserDTO user = adminUserService.disableUser(id);

        return ResponseEntity.ok(ApiResponse.success("User disabled", user));

    }



    @PutMapping("/users/{id}/enable")

    @Operation(summary = "Enable user")

    public ResponseEntity<ApiResponse<UserDTO>> enableUser(@PathVariable Long id) {

        UserDTO user = adminUserService.enableUser(id);

        return ResponseEntity.ok(ApiResponse.success("User enabled", user));

    }

}


