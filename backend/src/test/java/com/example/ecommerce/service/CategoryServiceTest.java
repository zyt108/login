package com.example.ecommerce.service;

import com.example.ecommerce.domain.Category;
import com.example.ecommerce.dto.request.CreateCategoryRequest;
import com.example.ecommerce.dto.request.UpdateCategoryRequest;
import com.example.ecommerce.dto.response.CategoryDTO;
import com.example.ecommerce.exception.BusinessException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void getAllCategories_shouldReturnActiveCategories() {
        Category category = buildCategory(1L, "数码");
        when(categoryRepository.findByDeletedFalseOrderBySortOrderAscNameAsc())
                .thenReturn(Collections.singletonList(category));

        assertThat(categoryService.getAllCategories()).hasSize(1);
    }

    @Test
    void getCategoryById_shouldThrow_whenNotFound() {
        when(categoryRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategoryById(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createCategory_shouldThrow_whenNameExists() {
        when(categoryRepository.existsByName("数码")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(new CreateCategoryRequest("数码", "描述")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Category name already exists");
    }

    @Test
    void createCategory_shouldSaveCategory() {
        when(categoryRepository.existsByName("数码")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            category.setId(1L);
            category.setCreatedAt(LocalDateTime.now());
            return category;
        });

        CategoryDTO result = categoryService.createCategory(new CreateCategoryRequest("数码", "描述"));

        assertThat(result.getName()).isEqualTo("数码");
    }

    @Test
    void updateCategory_shouldThrow_whenDuplicateName() {
        Category category = buildCategory(1L, "数码");
        when(categoryRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByName("家电")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.updateCategory(1L, new UpdateCategoryRequest("家电", null, null, null, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deleteCategory_shouldMarkDeleted() {
        Category category = buildCategory(1L, "数码");
        when(categoryRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(category));

        categoryService.deleteCategory(1L);

        assertThat(category.getDeleted()).isTrue();
        verify(categoryRepository).save(category);
    }

    private Category buildCategory(Long id, String name) {
        return Category.builder()
                .id(id)
                .name(name)
                .deleted(false)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
