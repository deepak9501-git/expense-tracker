package com.expensetracker.service;

import com.expensetracker.dto.CategoryRequest;
import com.expensetracker.dto.CategoryResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.exception.BadRequestException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> listForUser(Long userId) {
        return categoryRepository.findAvailableForUser(userId).stream()
                .map(CategoryResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        Category c = new Category();
        c.setName(request.getName().trim());
        c.setUserId(userId);
        return CategoryResponse.from(categoryRepository.save(c));
    }

    public Category getById(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    public String getCategoryName(Long categoryId) {
        return getById(categoryId).getName();
    }

    public void validateCategoryForUser(Long userId, Long categoryId) {
        Category c = getById(categoryId);
        if (c.getUserId() != null && !c.getUserId().equals(userId)) {
            throw new BadRequestException("Invalid category");
        }
    }
}
