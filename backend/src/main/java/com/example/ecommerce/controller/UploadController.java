package com.example.ecommerce.controller;

import com.example.ecommerce.dto.response.ApiResponse;
import com.example.ecommerce.dto.response.UploadResponseDTO;
import com.example.ecommerce.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/uploads")
@RequiredArgsConstructor
@Tag(name = "Upload", description = "File upload")
public class UploadController {

    private final FileStorageService fileStorageService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload image", description = "Upload a single image file")
    public ResponseEntity<ApiResponse<UploadResponseDTO>> upload(@RequestParam("file") MultipartFile file) {
        FileStorageService.StoredFile stored = fileStorageService.store(file);
        UploadResponseDTO response = UploadResponseDTO.builder()
                .url(stored.getUrl())
                .filename(stored.getFilename())
                .size(stored.getSize())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Upload successful", response));
    }
}
