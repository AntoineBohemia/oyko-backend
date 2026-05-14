package com.oyko.bank.data.repository;

import com.oyko.bank.data.model.BridgeConnectionModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BridgeConnectionRepository extends JpaRepository<BridgeConnectionModel, UUID> {

    List<BridgeConnectionModel> findAllByUserId(UUID userId);

    Optional<BridgeConnectionModel> findByIdAndUserId(UUID id, UUID userId);
}
