package com.example.ecommerce.service;

import com.example.ecommerce.domain.User;
import com.example.ecommerce.dto.response.UserDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminUserService adminUserService;

    @Test
    void listUsers_shouldReturnPage() {
        User user = User.builder().id(1L).username("u").email("u@x.com").role("USER")
                .createdAt(LocalDateTime.now()).deleted(false).build();
        when(userRepository.findByDeletedFalse(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(Collections.singletonList(user)));

        assertThat(adminUserService.listUsers(null, PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    @Test
    void disableUser_shouldMarkDeleted() {
        User user = User.builder().id(2L).username("u").email("u@x.com").role("USER").deleted(false)
                .createdAt(LocalDateTime.now()).build();
        when(userRepository.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserDTO result = adminUserService.disableUser(2L);

        assertThat(user.getDeleted()).isTrue();
        assertThat(result.getId()).isEqualTo(2L);
    }

    @Test
    void disableUser_shouldThrow_forAdmin() {
        User admin = User.builder().id(1L).role("ADMIN").deleted(false).build();
        when(userRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> adminUserService.disableUser(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不能禁用管理员账号");
    }
}
