package com.example.ecommerce.service;

import com.example.ecommerce.domain.User;
import com.example.ecommerce.domain.PasswordResetCode;
import com.example.ecommerce.dto.request.ChangePasswordRequest;
import com.example.ecommerce.dto.request.ForgotPasswordRequest;
import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.RegisterRequest;
import com.example.ecommerce.dto.request.ResetPasswordRequest;
import com.example.ecommerce.dto.request.UpdateProfileRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.UserDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.dto.response.ForgotPasswordResponse;
import com.example.ecommerce.repository.PasswordResetCodeRepository;
import com.example.ecommerce.repository.UserRepository;
import com.example.ecommerce.service.notify.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordResetCodeRepository passwordResetCodeRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailSender emailSender;

    @Value("${auth.password-reset.expose-code:false}")
    private boolean exposeResetCode;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final int RESET_CODE_EXPIRE_MINUTES = 15;

    public UserDTO register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email already exists");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role("USER")
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered: {}", savedUser.getEmail());
        return toUserDTO(savedUser);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException("Invalid email or password"));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new BusinessException("账号已被禁用");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("Invalid email or password");
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());
        log.info("User logged in: {}", user.getEmail());
        return LoginResponse.builder()
                .token(token)
                .user(toUserDTO(user))
                .build();
    }

    public UserDTO getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return toUserDTO(user);
    }

    @Transactional
    public UserDTO updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (!request.getUsername().equals(user.getUsername())
                && userRepository.existsByUsernameAndIdNot(request.getUsername(), userId)) {
            throw new BusinessException("Username already exists");
        }

        user.setUsername(request.getUsername());
        User updated = userRepository.save(user);
        log.info("User profile updated: userId={}", userId);
        return toUserDTO(updated);
    }

    @Transactional
    public ForgotPasswordResponse requestPasswordReset(ForgotPasswordRequest request) {
        final String[] generatedCode = {null};
        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            String code = String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1000000));
            generatedCode[0] = code;
            PasswordResetCode resetCode = PasswordResetCode.builder()
                    .email(user.getEmail())
                    .code(code)
                    .expiresAt(LocalDateTime.now().plusMinutes(RESET_CODE_EXPIRE_MINUTES))
                    .used(false)
                    .build();
            passwordResetCodeRepository.save(resetCode);
            emailSender.send(user.getEmail(), "密码重置验证码",
                    "您的验证码是 " + code + "，" + RESET_CODE_EXPIRE_MINUTES + "分钟内有效。");
        });
        log.info("Password reset requested for email={}", request.getEmail());
        return ForgotPasswordResponse.builder()
                .message("If the email exists, a verification code has been sent")
                .devCode(exposeResetCode ? generatedCode[0] : null)
                .build();
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetCode resetCode = passwordResetCodeRepository
                .findByEmailAndCodeAndUsedFalse(request.getEmail(), request.getCode().trim())
                .orElseThrow(() -> new BusinessException("验证码无效或已使用"));

        if (resetCode.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("验证码已过期");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException("用户不存在"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetCode.setUsed(true);
        passwordResetCodeRepository.save(resetCode);
        log.info("Password reset completed for email={}", request.getEmail());
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("Old password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException("New password must be different from old password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("User password changed: userId={}", userId);
    }

    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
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
}