package com.oyko.category;

import com.oyko.category.converter.CategoryConverter;
import com.oyko.category.data.model.CategoryModel;
import com.oyko.category.data.repository.CategoryRepository;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.shared.exception.ConflictException;
import com.oyko.shared.exception.ForbiddenException;
import com.oyko.shared.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryServiceTest {

    private CategoryRepository categoryRepository;
    private CategoryService categoryService;

    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        categoryService = new CategoryService(categoryRepository, new CategoryConverter());
    }

    @Test
    void shouldCreateCategory() {
        when(categoryRepository.existsByNameAndUserId("Courses", USER_ID)).thenReturn(false);
        when(categoryRepository.save(any(CategoryModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var category = categoryService.createCategory(USER_ID, "Courses", "shopping-cart", "#FF6B6B", false, 30000L);

        assertThat(category.name()).isEqualTo("Courses");
        assertThat(category.income()).isFalse();
        assertThat(category.system()).isFalse();
        assertThat(category.monthlyBudgetCents()).isEqualTo(30000L);
    }

    @Test
    void shouldThrowConflict_whenDuplicateName() {
        when(categoryRepository.existsByNameAndUserId("Courses", USER_ID)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(
                USER_ID, "Courses", null, null, false, null))
            .isInstanceOf(ConflictException.class)
            .hasMessageContaining("already exists");
    }

    @Test
    void shouldThrowValidation_whenBudgetOnIncomeCategory() {
        assertThatThrownBy(() -> categoryService.createCategory(
                USER_ID, "Salaire", null, null, true, 500000L))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("Budget is not allowed");
    }

    @Test
    void shouldThrowForbidden_whenUpdatingSystemCategory() {
        var systemCategory = createSystemCategory();
        when(categoryRepository.findByIdAndUserIdOrSystem(systemCategory.getId(), USER_ID))
            .thenReturn(Optional.of(systemCategory));

        assertThatThrownBy(() -> categoryService.updateCategory(
                USER_ID, systemCategory.getId(), "Renamed", null, null, null))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("cannot be renamed");
    }

    @Test
    void shouldAllowBudgetUpdate_onSystemCategory() {
        var systemCategory = createSystemCategory();
        when(categoryRepository.findByIdAndUserIdOrSystem(systemCategory.getId(), USER_ID))
            .thenReturn(Optional.of(systemCategory));
        when(categoryRepository.save(any(CategoryModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = categoryService.updateCategory(
                USER_ID, systemCategory.getId(), null, null, null, 40000L);

        verify(systemCategory).setMonthlyBudgetCents(40000L);
    }

    @Test
    void shouldThrowForbidden_whenDeletingSystemCategory() {
        var systemCategory = createSystemCategory();
        when(categoryRepository.findByIdAndUserIdOrSystem(systemCategory.getId(), USER_ID))
            .thenReturn(Optional.of(systemCategory));

        assertThatThrownBy(() -> categoryService.deleteCategory(USER_ID, systemCategory.getId()))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("cannot be deleted");
    }

    @Test
    void shouldListCategoriesIncludingSystem() {
        var userCat = new CategoryModel(UUID.randomUUID(), USER_ID, "Custom", null, null, false, null, 0);
        var systemCat = createSystemCategory();
        when(categoryRepository.findAllByUserIdOrSystemTrue(USER_ID)).thenReturn(List.of(systemCat, userCat));

        var categories = categoryService.listCategories(USER_ID);

        assertThat(categories).hasSize(2);
    }

    @Test
    void shouldDeleteUserCategory() {
        var model = new CategoryModel(UUID.randomUUID(), USER_ID, "Custom", null, null, false, null, 0);
        when(categoryRepository.findByIdAndUserIdOrSystem(model.getId(), USER_ID)).thenReturn(Optional.of(model));

        categoryService.deleteCategory(USER_ID, model.getId());

        verify(categoryRepository).delete(model);
    }

    private CategoryModel createSystemCategory() {
        // Use reflection-like approach: create via constructor then we need a system category
        // Since system=true categories have user_id=null, we use findByIdAndUserId which won't find them normally
        // For testing, we create a model that simulates a system category found via repository
        var model = mock(CategoryModel.class);
        UUID id = UUID.randomUUID();
        when(model.getId()).thenReturn(id);
        when(model.getUserId()).thenReturn(null);
        when(model.getName()).thenReturn("Alimentation");
        when(model.isSystem()).thenReturn(true);
        when(model.isIncome()).thenReturn(false);
        when(model.getCreatedAt()).thenReturn(java.time.Instant.now());
        return model;
    }
}
