package com.oyko.category.converter;

import com.oyko.category.data.model.CategoryModel;
import com.oyko.category.domain.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryConverter {

    public Category toDomain(CategoryModel model) {
        return new Category(
            model.getId(),
            model.getUserId(),
            model.getName(),
            model.getIcon(),
            model.getColor(),
            model.isIncome(),
            model.isSystem(),
            model.getMonthlyBudgetCents(),
            model.getSortOrder(),
            model.getCreatedAt()
        );
    }
}
