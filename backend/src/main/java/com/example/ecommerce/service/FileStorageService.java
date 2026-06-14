package com.example.ecommerce.service;

import com.example.ecommerce.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private static final DateTimeFormatter DATE_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    private final Path uploadRoot;
    private final long maxSizeBytes;
    private final List<String> allowedExtensions;

    public FileStorageService(
            @Value("${upload.dir:uploads}") String uploadDir,
            @Value("${upload.max-size-mb:5}") long maxSizeMb,
            @Value("${upload.allowed-extensions:jpg,jpeg,png,gif,webp}") String allowedExtensions) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeMb * 1024 * 1024;
        this.allowedExtensions = Arrays.asList(allowedExtensions.toLowerCase(Locale.ROOT).split(","));
    }

    @PostConstruct
    void initUploadDirectory() {
        try {
            Files.createDirectories(uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory: " + uploadRoot, e);
        }
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new BusinessException("文件大小超过限制");
        }

        String extension = resolveExtension(file.getOriginalFilename());
        if (!allowedExtensions.contains(extension)) {
            throw new BusinessException("不支持的图片格式");
        }

        String relativeDir = LocalDate.now().format(DATE_DIR);
        Path targetDir = uploadRoot.resolve(relativeDir);
        try {
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path targetFile = targetDir.resolve(filename);
            file.transferTo(targetFile.toFile());
            String url = "/uploads/" + relativeDir + "/" + filename;
            log.info("File uploaded: url={}, size={}", url, file.getSize());
            return new StoredFile(url, filename, file.getSize());
        } catch (IOException e) {
            log.error("Failed to store uploaded file", e);
            throw new BusinessException("文件上传失败");
        }
    }

    private String resolveExtension(String originalFilename) {
        String extension = StringUtils.getFilenameExtension(originalFilename);
        if (extension == null || extension.trim().isEmpty()) {
            throw new BusinessException("无法识别文件类型");
        }
        return extension.toLowerCase(Locale.ROOT);
    }

    public static class StoredFile {
        private final String url;
        private final String filename;
        private final long size;

        public StoredFile(String url, String filename, long size) {
            this.url = url;
            this.filename = filename;
            this.size = size;
        }

        public String getUrl() {
            return url;
        }

        public String getFilename() {
            return filename;
        }

        public long getSize() {
            return size;
        }
    }
}
