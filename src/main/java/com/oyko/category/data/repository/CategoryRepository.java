package com.oyko.category.data.repository;

import com.oyko.category.data.model.CategoryModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<CategoryModel, UUID> {

    @Query("SELECT c FROM CategoryModel c WHERE c.userId = :userId OR c.system = true ORDER BY c.sortOrder")
    List<CategoryModel> findAllByUserIdOrSystemTrue(UUID userId);

    Optional<CategoryModel> findByIdAndUserId(UUID id, UUID userId);

    @Query("SELECT c FROM CategoryModel c WHERE c.id = :id AND (c.userId = :userId OR c.system = true)")
    Optional<CategoryModel> findByIdAndUserIdOrSystem(UUID id, UUID userId);

    boolean existsByNameAndUserId(String name, UUID userId);
}
