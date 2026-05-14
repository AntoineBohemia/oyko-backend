package com.oyko.auth.data.repository;

import com.oyko.auth.data.model.EmailVerificationTokenModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationTokenModel, UUID> {

    Optional<EmailVerificationTokenModel> findByTokenHash(String tokenHash);

    Optional<EmailVerificationTokenModel> findTopByUserIdOrderByCreatedAtDesc(UUID userId);
}
