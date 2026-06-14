package com.example.ecommerce.service;

import com.example.ecommerce.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService(tempDir.toString(), 5, "jpg,png");
    }

    @Test
    void store_shouldSaveFileAndReturnUrl() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", "image-data".getBytes());

        FileStorageService.StoredFile stored = fileStorageService.store(file);

        assertThat(stored.getUrl()).startsWith("/uploads/");
        assertThat(stored.getUrl()).endsWith(".jpg");
        assertThat(stored.getSize()).isEqualTo(10);
    }

    @Test
    void store_shouldThrow_whenEmpty() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> fileStorageService.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("请选择要上传的文件");
    }

    @Test
    void store_shouldThrow_whenExtensionNotAllowed() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "pdf".getBytes());

        assertThatThrownBy(() -> fileStorageService.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不支持的图片格式");
    }
}
