package com.example.ecommerce.service;

import com.example.ecommerce.domain.User;
import com.example.ecommerce.dto.response.UserDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<UserDTO> listUsers(String role, Pageable pageable) {
        Page<User> users = isBlank(role)
                ? userRepository.findByDeletedFalse(pageable)
                : userRepository.findByDeletedFalseAndRole(role.toUpperCase(), pageable);
        return users.map(this::toUserDTO);
    }

    @Transactional
    public UserDTO disableUser(Long userId) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if ("ADMIN".equals(user.getRole())) {
            throw new BusinessException("不能禁用管理员账号");
        }
        user.setDeleted(true);
        User saved = userRepository.save(user);
        log.info("User disabled: userId={}", userId);
        return toUserDTO(saved);
    }

    @Transactional
    public UserDTO enableUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!Boolean.TRUE.equals(user.getDeleted())) {
            throw new BusinessException("用户未禁用");
        }
        user.setDeleted(false);
        User saved = userRepository.save(user);
        log.info("User enabled: userId={}", userId);
        return toUserDTO(saved);
    }

    private UserDTO toUserDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .createdAt(user.getCreatedAt().format(FORMATTER))
                .build();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
