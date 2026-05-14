package com.oyko.patrimony.data.repository;

import com.oyko.patrimony.data.model.LiabilityModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LiabilityRepository extends JpaRepository<LiabilityModel, UUID> {

    List<LiabilityModel> findAllByUserId(UUID userId);

    Optional<LiabilityModel> findByIdAndUserId(UUID id, UUID userId);
}
