package com.oyko.patrimony;

import com.oyko.patrimony.converter.LiabilityConverter;
import com.oyko.patrimony.data.model.LiabilityModel;
import com.oyko.patrimony.data.repository.LiabilityRepository;
import com.oyko.patrimony.domain.entity.LiabilityType;
import com.oyko.patrimony.domain.service.LiabilityService;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LiabilityServiceTest {

    private LiabilityRepository repository;
    private LiabilityService service;

    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        repository = mock(LiabilityRepository.class);
        service = new LiabilityService(repository, new LiabilityConverter());
    }

    @Test
    void shouldCreateLiability() {
        when(repository.save(any(LiabilityModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var liability = service.createLiability(
            USER_ID, "Prêt immobilier", LiabilityType.MORTGAGE, "BNP",
            20000000L, 15000000L, 325, 120000L, null, null, 5, null);

        assertThat(liability.name()).isEqualTo("Prêt immobilier");
        assertThat(liability.initialAmountCents()).isEqualTo(20000000L);
        assertThat(liability.currentAmountCents()).isEqualTo(15000000L);
    }

    @Test
    void shouldThrowValidation_whenCurrentExceedsInitial() {
        assertThatThrownBy(() -> service.createLiability(
                USER_ID, "Test", LiabilityType.CONSUMER_LOAN, null,
                10000L, 20000L, null, null, null, null, null, null))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("cannot exceed initial amount");
    }

    @Test
    void shouldCalculateNextPaymentSameMonth() {
        var today = LocalDate.of(2026, 5, 10);
        var next = LiabilityService.calculateNextPayment(15, today);
        assertThat(next).isEqualTo(LocalDate.of(2026, 5, 15));
    }

    @Test
    void shouldCalculateNextPaymentNextMonth() {
        var today = LocalDate.of(2026, 5, 20);
        var next = LiabilityService.calculateNextPayment(15, today);
        assertThat(next).isEqualTo(LocalDate.of(2026, 6, 15));
    }

    @Test
    void shouldHandleDay31InFebruary() {
        var today = LocalDate.of(2026, 2, 1);
        var next = LiabilityService.calculateNextPayment(31, today);
        assertThat(next).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void shouldSoftDeleteLiability() {
        var model = new LiabilityModel(UUID.randomUUID(), USER_ID, "Test", "MORTGAGE", 1000000L, 500000L);
        when(repository.findByIdAndUserId(model.getId(), USER_ID)).thenReturn(Optional.of(model));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteLiability(USER_ID, model.getId());

        assertThat(model.getDeletedAt()).isNotNull();
        verify(repository).save(model);
    }

    @Test
    void shouldThrowNotFound_whenLiabilityNotOwned() {
        UUID fakeId = UUID.randomUUID();
        when(repository.findByIdAndUserId(fakeId, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteLiability(USER_ID, fakeId))
            .isInstanceOf(NotFoundException.class);
    }
}
