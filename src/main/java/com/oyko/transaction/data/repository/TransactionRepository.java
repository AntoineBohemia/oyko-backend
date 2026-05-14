package com.oyko.transaction.data.repository;

import com.oyko.transaction.data.model.TransactionModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionModel, UUID> {

    @Query("""
        SELECT t FROM TransactionModel t
        WHERE t.accountId IN :accountIds
        AND (:categoryId IS NULL OR t.categoryId = :categoryId)
        AND (CAST(:startDate AS java.time.LocalDate) IS NULL OR t.transactionDate >= :startDate)
        AND (CAST(:endDate AS java.time.LocalDate) IS NULL OR t.transactionDate <= :endDate)
        AND (:search IS NULL OR LOWER(CAST(t.label AS String)) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%')))
        ORDER BY t.transactionDate DESC, t.createdAt DESC
        """)
    Page<TransactionModel> findByFilters(List<UUID> accountIds, UUID categoryId,
                                          LocalDate startDate, LocalDate endDate,
                                          String search, Pageable pageable);

    Optional<TransactionModel> findByAccountIdInAndId(List<UUID> accountIds, UUID id);

    boolean existsByAccountIdAndExternalId(UUID accountId, String externalId);
}
