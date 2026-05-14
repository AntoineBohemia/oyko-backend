package com.oyko.category.domain.service;

import com.oyko.category.converter.CategoryConverter;
import com.oyko.category.data.model.CategoryModel;
import com.oyko.category.data.repository.CategoryRepository;
import com.oyko.category.domain.entity.Category;
import com.oyko.shared.exception.ConflictException;
import com.oyko.shared.exception.ForbiddenException;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryConverter categoryConverter;

    public CategoryService(CategoryRepository categoryRepository, CategoryConverter categoryConverter) {
        this.categoryRepository = categoryRepository;
        this.categoryConverter = categoryConverter;
    }

    @Transactional(readOnly = true)
    public List<Category> listCategories(UUID userId) {
        return categoryRepository.findAllByUserIdOrSystemTrue(userId).stream()
            .map(categoryConverter::toDomain)
            .toList();
    }

    public Category createCategory(UUID userId, String name, String icon, String color,
                                    boolean income, Long monthlyBudgetCents) {
        if (income && monthlyBudgetCents != null) {
            throw new ValidationException("BUDGET_ON_INCOME", "Budget is not allowed on income categories");
        }

        if (categoryRepository.existsByNameAndUserId(name, userId)) {
            throw new ConflictException("CATEGORY_ALREADY_EXISTS", "A category with this name already exists");
        }

        var model = new CategoryModel(
            UUID.randomUUID(),
            userId,
            name,
            icon,
            color,
            income,
            monthlyBudgetCents,
            0
        );

        categoryRepository.save(model);
        return categoryConverter.toDomain(model);
    }

    public Category updateCategory(UUID userId, UUID categoryId, String name, String icon,
                                    String color, Long monthlyBudgetCents) {
        var model = findOwnedCategory(userId, categoryId);

        if (name != null) {
            if (model.isSystem()) {
                throw new ForbiddenException("SYSTEM_CATEGORY_PROTECTED", "System categories cannot be renamed");
            }
            model.setName(name);
        }
        if (icon != null) {
            if (model.isSystem()) {
                throw new ForbiddenException("SYSTEM_CATEGORY_PROTECTED", "System category icons cannot be modified");
            }
            model.setIcon(icon);
        }
        if (color != null) {
            if (model.isSystem()) {
                throw new ForbiddenException("SYSTEM_CATEGORY_PROTECTED", "System category colors cannot be modified");
            }
            model.setColor(color);
        }
        if (monthlyBudgetCents != null) {
            if (model.isIncome()) {
                throw new ValidationException("BUDGET_ON_INCOME", "Budget is not allowed on income categories");
            }
            model.setMonthlyBudgetCents(monthlyBudgetCents);
        }

        model.setUpdatedAt(Instant.now());
        categoryRepository.save(model);
        return categoryConverter.toDomain(model);
    }

    public void deleteCategory(UUID userId, UUID categoryId) {
        var model = findOwnedCategory(userId, categoryId);

        if (model.isSystem()) {
            throw new ForbiddenException("SYSTEM_CATEGORY_PROTECTED", "System categories cannot be deleted");
        }

        categoryRepository.delete(model);
    }

    private CategoryModel findOwnedCategory(UUID userId, UUID categoryId) {
        return categoryRepository.findByIdAndUserIdOrSystem(categoryId, userId)
            .orElseThrow(() -> new NotFoundException("CATEGORY_NOT_FOUND", "Category not found"));
    }
}
