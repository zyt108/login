package com.example.ecommerce.exception;

import com.example.ecommerce.dto.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleResourceNotFoundException_shouldReturn404() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResourceNotFoundException(
                new ResourceNotFoundException("Product", 1L));

        assertThat(response.getStatusCodeValue()).isEqualTo(404);
        assertThat(response.getBody().getCode()).isEqualTo(404);
    }

    @Test
    void handleBusinessException_shouldReturn400() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleBusinessException(
                new BusinessException("业务错误"));

        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).isEqualTo("业务错误");
    }

    @Test
    void handleAccessDeniedException_shouldReturn403() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleAccessDeniedException(
                new AccessDeniedException("denied"));

        assertThat(response.getStatusCodeValue()).isEqualTo(403);
    }

    @Test
    void handleException_shouldReturn500() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleException(new RuntimeException("boom"));

        assertThat(response.getStatusCodeValue()).isEqualTo(500);
    }

    @Test
    void handleValidationExceptions_shouldReturnFieldErrors() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new FieldError("target", "email", "Invalid email"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ApiResponse<java.util.Map<String, String>>> response =
                handler.handleValidationExceptions(ex);

        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody().getData()).containsEntry("email", "Invalid email");
    }
}
