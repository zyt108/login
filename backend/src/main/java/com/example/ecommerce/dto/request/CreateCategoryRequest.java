package com.example.ecommerce.dto.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateCategoryRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 50, message = "Name cannot exceed 50 characters")
    private String name;

    @Size(max = 200, message = "Description cannot exceed 200 characters")
    private String description;

    @Size(max = 20, message = "Icon cannot exceed 20 characters")
    private String icon;

    private Integer sortOrder;

    @Size(max = 500, message = "Cover image URL cannot exceed 500 characters")
    private String coverImage;

    public CreateCategoryRequest(String name, String description) {
        this.name = name;
        this.description = description;
    }
}