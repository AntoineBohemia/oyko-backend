package com.oyko.auth;

import com.oyko.auth.converter.UserConverter;
import com.oyko.auth.data.model.UserModel;
import com.oyko.auth.data.repository.EmailVerificationTokenRepository;
import com.oyko.auth.data.repository.RefreshTokenRepository;
import com.oyko.auth.data.repository.UserRepository;
import com.oyko.auth.domain.service.AuthService;
import com.oyko.auth.domain.service.EmailService;
import com.oyko.auth.domain.service.JwtService;
import com.oyko.shared.exception.ConflictException;
import com.oyko.shared.exception.ForbiddenException;
import com.oyko.shared.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private UserRepository userRepository;
    private RefreshTokenRepository refreshTokenRepository;
    private EmailVerificationTokenRepository verificationTokenRepository;
    private JwtService jwtService;
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private EmailService emailService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        verificationTokenRepository = mock(EmailVerificationTokenRepository.class);
        jwtService = mock(JwtService.class);
        passwordEncoder = mock(org.springframework.security.crypto.password.PasswordEncoder.class);
        emailService = mock(EmailService.class);
        when(jwtService.hashToken(anyString())).thenReturn("hashed-token");
        when(verificationTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        authService = new AuthService(userRepository, refreshTokenRepository, verificationTokenRepository,
            jwtService, passwordEncoder, new UserConverter(), emailService, "http://localhost:3000");
    }

    @Test
    void shouldRegisterUser_whenEmailNotTaken() {
        when(userRepository.existsByEmail("test@oyko.space")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("$2a$12$hashedvalue");
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var user = authService.register("test@oyko.space", "Password123", "Antoine", "Moulin");

        assertThat(user.email()).isEqualTo("test@oyko.space");
        assertThat(user.firstName()).isEqualTo("Antoine");
        verify(emailService).sendVerificationEmail(anyString(), anyString(), anyString());
    }

    @Test
    void shouldThrowConflict_whenEmailAlreadyExists() {
        when(userRepository.existsByEmail("taken@oyko.space")).thenReturn(true);

        assertThatThrownBy(() -> authService.register("taken@oyko.space", "Password123", "A", "B"))
            .isInstanceOf(ConflictException.class)
            .hasMessageContaining("Email already in use");
    }

    @Test
    void shouldHashPassword_beforeStoring() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode("MySecret123")).thenReturn("$2a$12$encodedhash");
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.register("hash@oyko.space", "MySecret123", "A", "B");

        ArgumentCaptor<UserModel> captor = ArgumentCaptor.forClass(UserModel.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$12$encodedhash");
    }

    @Test
    void shouldLogin_whenCredentialsValidAndEmailVerified() {
        var model = createVerifiedUser();
        when(userRepository.findByEmail("test@oyko.space")).thenReturn(Optional.of(model));
        when(passwordEncoder.matches("Password123", "$2a$12$hash")).thenReturn(true);
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateAccessToken(any(UUID.class), anyString())).thenReturn("access-jwt");
        when(jwtService.generateRefreshTokenValue()).thenReturn("refresh-value");
        when(jwtService.hashToken("refresh-value")).thenReturn("hashed-refresh");
        when(jwtService.getRefreshTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = authService.login("test@oyko.space", "Password123");

        assertThat(result.accessToken()).isEqualTo("access-jwt");
        assertThat(result.refreshToken()).isEqualTo("refresh-value");
        assertThat(result.user().email()).isEqualTo("test@oyko.space");
    }

    @Test
    void shouldThrowUnauthorized_whenEmailNotVerified() {
        var model = new UserModel(UUID.randomUUID(), "test@oyko.space", "$2a$12$hash", "A", "B");
        when(userRepository.findByEmail("test@oyko.space")).thenReturn(Optional.of(model));
        when(passwordEncoder.matches("Password123", "$2a$12$hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login("test@oyko.space", "Password123"))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("vérifier votre email");
    }

    @Test
    void shouldThrowUnauthorized_whenPasswordIncorrect() {
        var model = createVerifiedUser();
        when(userRepository.findByEmail("test@oyko.space")).thenReturn(Optional.of(model));
        when(passwordEncoder.matches("wrong", "$2a$12$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login("test@oyko.space", "wrong"))
            .isInstanceOf(UnauthorizedException.class)
            .hasMessageContaining("Invalid email or password");
    }

    @Test
    void shouldThrowUnauthorized_whenEmailNotFound() {
        when(userRepository.findByEmail("unknown@oyko.space")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("unknown@oyko.space", "Password123"))
            .isInstanceOf(UnauthorizedException.class)
            .hasMessageContaining("Invalid email or password");
    }

    private UserModel createVerifiedUser() {
        var model = new UserModel(UUID.randomUUID(), "test@oyko.space", "$2a$12$hash", "A", "B");
        model.setEmailVerifiedAt(Instant.now());
        return model;
    }
}
