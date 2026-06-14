package com.example.ecommerce.service;

import com.example.ecommerce.domain.User;
import com.example.ecommerce.domain.PasswordResetCode;
import com.example.ecommerce.dto.request.ChangePasswordRequest;
import com.example.ecommerce.dto.request.ForgotPasswordRequest;
import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.RegisterRequest;
import com.example.ecommerce.dto.request.ResetPasswordRequest;
import com.example.ecommerce.dto.request.UpdateProfileRequest;
import com.example.ecommerce.dto.response.ForgotPasswordResponse;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.UserDTO;
import com.example.ecommerce.service.notify.EmailSender;
import org.springframework.test.util.ReflectionTestUtils;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.PasswordResetCodeRepository;
import com.example.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetCodeRepository passwordResetCodeRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private EmailSender emailSender;

    @InjectMocks
    private UserService userService;

    @Test
    void register_shouldCreateUser_whenEmailNotExists() {
        RegisterRequest request = new RegisterRequest("zhangsan", "zhangsan@example.com", "password123");

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            user.setCreatedAt(LocalDateTime.now());
            return user;
        });

        UserDTO result = userService.register(request);

        assertThat(result.getEmail()).isEqualTo("zhangsan@example.com");
        assertThat(result.getRole()).isEqualTo("USER");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_shouldThrow_whenEmailExists() {
        RegisterRequest request = new RegisterRequest("zhangsan", "zhangsan@example.com", "password123");
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Email already exists");
    }

    @Test
    void login_shouldReturnToken_whenCredentialsValid() {
        LoginRequest request = new LoginRequest("zhangsan@example.com", "password123");
        User user = User.builder()
                .id(1L)
                .username("zhangsan")
                .email("zhangsan@example.com")
                .password("encoded-password")
                .role("USER")
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.getPassword(), user.getPassword())).thenReturn(true);
        when(jwtService.generateToken(user.getId(), user.getEmail(), user.getRole())).thenReturn("jwt-token");

        LoginResponse response = userService.login(request);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUser().getEmail()).isEqualTo("zhangsan@example.com");
    }

    @Test
    void login_shouldThrow_whenPasswordInvalid() {
        LoginRequest request = new LoginRequest("zhangsan@example.com", "wrong");
        User user = User.builder()
                .id(1L)
                .email("zhangsan@example.com")
                .password("encoded-password")
                .role("USER")
                .build();

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> userService.login(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void getCurrentUser_shouldReturnUser_whenExists() {
        User user = User.builder()
                .id(1L)
                .username("zhangsan")
                .email("zhangsan@example.com")
                .role("USER")
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserDTO result = userService.getCurrentUser(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("zhangsan");
    }

    @Test
    void getCurrentUser_shouldThrow_whenUserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getCurrentUser(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateProfile_shouldUpdateUsername() {
        User user = User.builder()
                .id(1L)
                .username("oldname")
                .email("user@example.com")
                .password("encoded")
                .role("USER")
                .createdAt(LocalDateTime.now())
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsernameAndIdNot("newname", 1L)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);

        UserDTO result = userService.updateProfile(1L, new UpdateProfileRequest("newname"));

        assertThat(result.getUsername()).isEqualTo("newname");
    }

    @Test
    void changePassword_shouldUpdate_whenOldPasswordValid() {
        User user = User.builder()
                .id(1L)
                .username("user")
                .email("user@example.com")
                .password("encoded-old")
                .role("USER")
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldpass", "encoded-old")).thenReturn(true);
        when(passwordEncoder.matches("newpass123", "encoded-old")).thenReturn(false);
        when(passwordEncoder.encode("newpass123")).thenReturn("encoded-new");

        userService.changePassword(1L, new ChangePasswordRequest("oldpass", "newpass123"));

        assertThat(user.getPassword()).isEqualTo("encoded-new");
        verify(userRepository).save(user);
    }

    @Test
    void changePassword_shouldThrow_whenOldPasswordWrong() {
        User user = User.builder().id(1L).password("encoded").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, new ChangePasswordRequest("wrong", "newpass123")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Old password is incorrect");
    }

    @Test
    void requestPasswordReset_shouldSaveCode_whenUserExists() {
        ReflectionTestUtils.setField(userService, "exposeResetCode", true);
        User user = User.builder().id(1L).email("user@example.com").build();
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordResetCodeRepository.save(any(PasswordResetCode.class))).thenAnswer(invocation -> {
            PasswordResetCode code = invocation.getArgument(0);
            code.setId(1L);
            return code;
        });

        ForgotPasswordResponse response = userService.requestPasswordReset(
                new ForgotPasswordRequest("user@example.com"));

        verify(passwordResetCodeRepository).save(any(PasswordResetCode.class));
        verify(emailSender).send(anyString(), anyString(), anyString());
        assertThat(response.getDevCode()).isNotBlank();
    }

    @Test
    void resetPassword_shouldUpdatePassword_whenCodeValid() {
        PasswordResetCode resetCode = PasswordResetCode.builder()
                .email("user@example.com")
                .code("123456")
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .used(false)
                .build();
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .password("old-encoded")
                .build();

        when(passwordResetCodeRepository.findByEmailAndCodeAndUsedFalse("user@example.com", "123456"))
                .thenReturn(Optional.of(resetCode));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpass123")).thenReturn("new-encoded");

        userService.resetPassword(new ResetPasswordRequest("user@example.com", "123456", "newpass123"));

        assertThat(user.getPassword()).isEqualTo("new-encoded");
        assertThat(resetCode.getUsed()).isTrue();
    }

    @Test
    void resetPassword_shouldThrow_whenCodeExpired() {
        PasswordResetCode resetCode = PasswordResetCode.builder()
                .email("user@example.com")
                .code("123456")
                .expiresAt(LocalDateTime.now().minusMinutes(1))
                .used(false)
                .build();
        when(passwordResetCodeRepository.findByEmailAndCodeAndUsedFalse("user@example.com", "123456"))
                .thenReturn(Optional.of(resetCode));

        assertThatThrownBy(() -> userService.resetPassword(
                new ResetPasswordRequest("user@example.com", "123456", "newpass123")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("验证码已过期");
    }
}
