package com.oyko.recurring.data.repository;

import com.oyko.recurring.data.model.RecurringChargeModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecurringChargeRepository extends JpaRepository<RecurringChargeModel, UUID> {

    List<RecurringChargeModel> findAllByUserId(UUID userId);

    Optional<RecurringChargeModel> findByIdAndUserId(UUID id, UUID userId);
}
