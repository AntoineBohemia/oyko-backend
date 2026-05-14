package com.oyko.patrimony.data.repository;

import com.oyko.patrimony.data.model.InvestmentModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvestmentRepository extends JpaRepository<InvestmentModel, UUID> {

    List<InvestmentModel> findAllByUserId(UUID userId);

    Optional<InvestmentModel> findByIdAndUserId(UUID id, UUID userId);
}
