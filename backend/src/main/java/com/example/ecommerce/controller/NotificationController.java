package com.example.ecommerce.controller;

import com.example.ecommerce.common.SecurityUtils;
import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.NotificationDTO;
import com.example.ecommerce.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification API", description = "User notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List notifications", description = "Get current user notifications")
    public ResponseEntity<ApiResponse<Page<NotificationDTO>>> list(
            Authentication authentication,
            Pageable pageable) {
        Long userId = SecurityUtils.getUserId(authentication);
        Page<NotificationDTO> notifications = notificationService.getNotifications(userId, pageable);
        return ResponseEntity.ok(ApiResponse.success(notifications));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Unread count", description = "Get unread notification count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(Authentication authentication) {
        Long userId = SecurityUtils.getUserId(authentication);
        long count = notificationService.getUnreadCount(userId);
        Map<String, Long> body = new HashMap<>();
        body.put("count", count);
        return ResponseEntity.ok(ApiResponse.success(body));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark read", description = "Mark a notification as read")
    public ResponseEntity<ApiResponse<NotificationDTO>> markRead(
            Authentication authentication,
            @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId(authentication);
        NotificationDTO notification = notificationService.markAsRead(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Marked as read", notification));
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark all read", description = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead(Authentication authentication) {
        Long userId = SecurityUtils.getUserId(authentication);
        int updated = notificationService.markAllAsRead(userId);
        Map<String, Integer> body = new HashMap<>();
        body.put("updated", updated);
        return ResponseEntity.ok(ApiResponse.success("All marked as read", body));
    }
}
