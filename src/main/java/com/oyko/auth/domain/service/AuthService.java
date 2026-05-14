package com.oyko.auth.domain.service;

import com.oyko.auth.converter.UserConverter;
import com.oyko.auth.data.model.EmailVerificationTokenModel;
import com.oyko.auth.data.model.RefreshTokenModel;
import com.oyko.auth.data.model.UserModel;
import com.oyko.auth.data.repository.EmailVerificationTokenRepository;
import com.oyko.auth.data.repository.RefreshTokenRepository;
import com.oyko.auth.data.repository.UserRepository;
import com.oyko.auth.domain.entity.User;
import com.oyko.shared.exception.ConflictException;
import com.oyko.shared.exception.ForbiddenException;
import com.oyko.shared.exception.GoneException;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.TooManyRequestsException;
import com.oyko.shared.exception.UnauthorizedException;
import com.oyko.shared.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserConverter userConverter;
    private final EmailService emailService;
    private final String frontendBaseUrl;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       EmailVerificationTokenRepository verificationTokenRepository,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder,
                       UserConverter userConverter,
                       EmailService emailService,
                       @Value("${oyko.frontend.base-url:http://localhost:3000}") String frontendBaseUrl) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userConverter = userConverter;
        this.emailService = emailService;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public User register(String email, String password, String firstName, String lastName) {
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "Email already in use");
        }

        var model = new UserModel(
            UUID.randomUUID(),
            email,
            passwordEncoder.encode(password),
            firstName,
            lastName
        );

        userRepository.save(model);

        String token = UUID.randomUUID().toString();
        String tokenHash = jwtService.hashToken(token);
        var verificationToken = new EmailVerificationTokenModel(
            UUID.randomUUID(),
            model.getId(),
            tokenHash,
            Instant.now().plus(24, ChronoUnit.HOURS)
        );
        verificationTokenRepository.save(verificationToken);

        String verificationUrl = frontendBaseUrl + "/api/auth/verify-callback?token=" + token;
        emailService.sendVerificationEmail(email, firstName, verificationUrl);

        log.info("User {} registered, verification email sent", model.getId());
        return userConverter.toDomain(model);
    }

    public void verifyEmail(String token) {
        String tokenHash = jwtService.hashToken(token);
        var verificationToken = verificationTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ValidationException("INVALID_VERIFICATION_TOKEN", "Invalid verification token"));

        if (verificationToken.isUsed()) {
            return; // Idempotent: already verified, no error
        }
        if (verificationToken.isExpired()) {
            throw new GoneException("TOKEN_EXPIRED", "Le lien de vérification a expiré. Demandez un nouvel email.");
        }

        verificationToken.setUsedAt(Instant.now());
        verificationTokenRepository.save(verificationToken);

        var user = userRepository.findById(verificationToken.getUserId())
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));
        user.setEmailVerifiedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        log.info("User {} email verified", user.getId());
    }

    public void autoVerifyEmail(String email) {
        var model = userRepository.findByEmail(email)
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));

        if (model.getEmailVerifiedAt() != null) {
            return; // Already verified
        }

        model.setEmailVerifiedAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        userRepository.save(model);

        log.info("User {} email auto-verified (dev mode)", model.getId());
    }

    /**
     * Resend verification email. Returns silently for unknown/already-verified emails
     * (anti-enumeration). Rate-limited to 1 email per 60 seconds.
     */
    public void resendVerification(String email) {
        var modelOpt = userRepository.findByEmail(email);

        // Anti-enumeration: silent return if email not found or already verified
        if (modelOpt.isEmpty() || modelOpt.get().getEmailVerifiedAt() != null) {
            return;
        }

        var model = modelOpt.get();

        // Rate limit: check last token creation time for this user
        var lastToken = verificationTokenRepository.findTopByUserIdOrderByCreatedAtDesc(model.getId());
        if (lastToken.isPresent()) {
            Instant cooldownEnd = lastToken.get().getCreatedAt().plus(60, ChronoUnit.SECONDS);
            if (Instant.now().isBefore(cooldownEnd)) {
                throw new TooManyRequestsException("TOO_MANY_REQUESTS",
                    "Veuillez patienter avant de demander un nouvel email.");
            }
        }

        String token = UUID.randomUUID().toString();
        String tokenHash = jwtService.hashToken(token);
        var verificationToken = new EmailVerificationTokenModel(
            UUID.randomUUID(),
            model.getId(),
            tokenHash,
            Instant.now().plus(24, ChronoUnit.HOURS)
        );
        verificationTokenRepository.save(verificationToken);

        String verificationUrl = frontendBaseUrl + "/api/auth/verify-callback?token=" + token;
        emailService.sendVerificationEmail(email, model.getFirstName(), verificationUrl);

        log.info("Verification email resent for user {}", model.getId());
    }

    public record LoginResult(User user, String accessToken, String refreshToken) {
    }

    public LoginResult login(String email, String password) {
        var model = userRepository.findByEmail(email)
            .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password"));

        if (!passwordEncoder.matches(password, model.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password");
        }

        if (model.getEmailVerifiedAt() == null) {
            throw new ForbiddenException("EMAIL_NOT_VERIFIED", "Veuillez vérifier votre email avant de vous connecter.");
        }

        model.setLastLoginAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        userRepository.save(model);

        String accessToken = jwtService.generateAccessToken(model.getId(), model.getEmail());
        String refreshTokenValue = jwtService.generateRefreshTokenValue();
        String tokenHash = jwtService.hashToken(refreshTokenValue);

        var refreshToken = new RefreshTokenModel(
            UUID.randomUUID(),
            model.getId(),
            tokenHash,
            jwtService.getRefreshTokenExpiry()
        );
        refreshTokenRepository.save(refreshToken);

        log.info("User {} logged in", model.getId());
        return new LoginResult(userConverter.toDomain(model), accessToken, refreshTokenValue);
    }

    public LoginResult refresh(String refreshTokenValue) {
        String tokenHash = jwtService.hashToken(refreshTokenValue);
        var token = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ValidationException("INVALID_REFRESH_TOKEN", "Invalid refresh token"));

        if (token.isRevoked() || token.isExpired()) {
            throw new ValidationException("INVALID_REFRESH_TOKEN", "Refresh token expired or revoked");
        }

        token.setRevokedAt(Instant.now());
        refreshTokenRepository.save(token);

        var user = userRepository.findById(token.getUserId())
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));

        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String newRefreshValue = jwtService.generateRefreshTokenValue();
        String newTokenHash = jwtService.hashToken(newRefreshValue);

        var newRefreshToken = new RefreshTokenModel(
            UUID.randomUUID(),
            user.getId(),
            newTokenHash,
            jwtService.getRefreshTokenExpiry()
        );
        refreshTokenRepository.save(newRefreshToken);

        return new LoginResult(userConverter.toDomain(user), newAccessToken, newRefreshValue);
    }

    public void logout(String refreshTokenValue) {
        String tokenHash = jwtService.hashToken(refreshTokenValue);
        refreshTokenRepository.findByTokenHash(tokenHash)
            .ifPresent(token -> {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            });
    }

    @Transactional(readOnly = true)
    public User getCurrentUser(UUID userId) {
        var model = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));
        return userConverter.toDomain(model);
    }

    public User updateProfile(UUID userId, String firstName, String lastName,
                              BigDecimal monthlyIncomeEuros, BigDecimal savingsGoalEuros,
                              String managementMode) {
        var model = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));

        if (firstName != null) model.setFirstName(firstName);
        if (lastName != null) model.setLastName(lastName);
        if (monthlyIncomeEuros != null) model.setMonthlyIncomeCents(toCents(monthlyIncomeEuros));
        if (savingsGoalEuros != null) model.setSavingsGoalCents(toCents(savingsGoalEuros));
        if (managementMode != null) model.setManagementMode(mapManagementMode(managementMode));

        model.setUpdatedAt(Instant.now());
        userRepository.save(model);
        return userConverter.toDomain(model);
    }

    public void resetData(UUID userId, String password) {
        var model = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));

        if (!passwordEncoder.matches(password, model.getPasswordHash())) {
            throw new ValidationException("INVALID_PASSWORD", "Invalid password");
        }

        model.setMonthlyIncomeCents(null);
        model.setSavingsGoalCents(null);
        model.setOnboardingCompleted(false);
        model.setOnboardingCompletedAt(null);
        model.setUpdatedAt(Instant.now());
        userRepository.save(model);

        log.info("User {} data reset", userId);
    }

    private Long toCents(BigDecimal euros) {
        return euros.movePointRight(2).longValueExact();
    }

    private String mapManagementMode(String frenchMode) {
        return switch (frenchMode) {
            case "budget" -> "BUDGET_ONLY";
            case "patrimoine" -> "PATRIMONY_ONLY";
            case "complet" -> "FULL";
            default -> throw new ValidationException("INVALID_MANAGEMENT_MODE",
                "Mode must be: budget, patrimoine, or complet");
        };
    }
}
