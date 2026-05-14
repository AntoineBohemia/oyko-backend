package com.oyko.auth.data.repository;

import com.oyko.auth.data.model.RefreshTokenModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenModel, UUID> {

    Optional<RefreshTokenModel> findByTokenHash(String tokenHash);
}
