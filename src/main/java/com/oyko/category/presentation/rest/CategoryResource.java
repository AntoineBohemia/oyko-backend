package com.oyko.category.presentation.rest;

import com.oyko.category.domain.entity.Category;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.category.presentation.api.request.CreateCategoryRequest;
import com.oyko.category.presentation.api.request.UpdateCategoryRequest;
import com.oyko.category.presentation.api.response.CategoryResponse;
import com.oyko.shared.exception.ValidationException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/categories", produces = MediaType.APPLICATION_JSON_VALUE)
public class CategoryResource {

    private final CategoryService categoryService;

    public CategoryResource(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "List categories (system + user)")
    public List<CategoryResponse> listCategories(@AuthenticationPrincipal UUID userId,
                                       @RequestParam(required = false) String type) {
        var categories = categoryService.listCategories(userId);

        if (type != null) {
            boolean income = parseType(type);
            categories = categories.stream()
                .filter(c -> c.income() == income)
                .toList();
        }

        return categories.stream()
            .map(this::toResponse)
            .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a user category")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Category created"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "409", description = "Category name already exists")
    })
    public CategoryResponse createCategory(@AuthenticationPrincipal UUID userId,
                                   @Valid @RequestBody CreateCategoryRequest request) {
        boolean income = parseType(request.type());
        Long budgetCents = request.budgetMensuel() != null
            ? request.budgetMensuel().movePointRight(2).longValueExact()
            : null;

        var category = categoryService.createCategory(
            userId, request.nom(), request.icone(), request.couleur(), income, budgetCents);
        return toResponse(category);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Category updated"),
        @ApiResponse(responseCode = "403", description = "System category protected"),
        @ApiResponse(responseCode = "404", description = "Category not found")
    })
    public CategoryResponse updateCategory(@AuthenticationPrincipal UUID userId,
                                   @PathVariable UUID id,
                                   @Valid @RequestBody UpdateCategoryRequest request) {
        Long budgetCents = request.budgetMensuel() != null
            ? request.budgetMensuel().movePointRight(2).longValueExact()
            : null;

        var category = categoryService.updateCategory(
            userId, id, request.nom(), request.icone(), request.couleur(), budgetCents);
        return toResponse(category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a category")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Category deleted"),
        @ApiResponse(responseCode = "403", description = "System category protected"),
        @ApiResponse(responseCode = "404", description = "Category not found")
    })
    public void deleteCategory(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        categoryService.deleteCategory(userId, id);
    }

    private CategoryResponse toResponse(Category category) {
        BigDecimal budgetEuros = category.monthlyBudgetCents() != null
            ? BigDecimal.valueOf(category.monthlyBudgetCents()).movePointLeft(2)
            : null;

        return new CategoryResponse(
            category.id(),
            category.name(),
            category.icon(),
            category.color(),
            category.income() ? "revenu" : "depense",
            budgetEuros
        );
    }

    private boolean parseType(String frenchType) {
        return switch (frenchType) {
            case "depense" -> false;
            case "revenu" -> true;
            default -> throw new ValidationException("INVALID_CATEGORY_TYPE",
                "Type must be: depense or revenu");
        };
    }
}
