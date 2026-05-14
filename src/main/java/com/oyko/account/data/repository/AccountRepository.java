package com.oyko.account.data.repository;

import com.oyko.account.data.model.AccountModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<AccountModel, UUID> {

    List<AccountModel> findAllByUserId(UUID userId);

    Optional<AccountModel> findByIdAndUserId(UUID id, UUID userId);
}
