package com.oyko.recurring;

import com.oyko.recurring.converter.RecurringChargeConverter;
import com.oyko.recurring.data.model.RecurringChargeModel;
import com.oyko.recurring.data.repository.RecurringChargeRepository;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.recurring.domain.service.RecurringChargeService;
import com.oyko.shared.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecurringChargeServiceTest {

    private RecurringChargeRepository repository;
    private RecurringChargeService service;

    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        repository = mock(RecurringChargeRepository.class);
        service = new RecurringChargeService(repository, new RecurringChargeConverter());
    }

    @Test
    void shouldCreateCharge() {
        when(repository.save(any(RecurringChargeModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var charge = service.createCharge(USER_ID, "Netflix", null, 1599L, Frequency.MONTHLY,
            15, null, null, null, null, null, null);

        assertThat(charge.name()).isEqualTo("Netflix");
        assertThat(charge.amountCents()).isEqualTo(1599L);
        assertThat(charge.frequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(charge.nextOccurrenceDate()).isNotNull();
    }

    @Test
    void shouldToggleCharge() {
        var model = new RecurringChargeModel(UUID.randomUUID(), USER_ID, "Spotify", 999L, "MONTHLY");
        when(repository.findByIdAndUserId(model.getId(), USER_ID)).thenReturn(Optional.of(model));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var toggled = service.toggleCharge(USER_ID, model.getId());

        assertThat(toggled.active()).isFalse();
    }

    @Test
    void shouldSoftDeleteCharge() {
        var model = new RecurringChargeModel(UUID.randomUUID(), USER_ID, "Test", 1000L, "MONTHLY");
        when(repository.findByIdAndUserId(model.getId(), USER_ID)).thenReturn(Optional.of(model));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteCharge(USER_ID, model.getId());

        assertThat(model.getDeletedAt()).isNotNull();
        verify(repository).save(model);
    }

    @Test
    void shouldThrowNotFound_whenChargeNotOwned() {
        UUID fakeId = UUID.randomUUID();
        when(repository.findByIdAndUserId(fakeId, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteCharge(USER_ID, fakeId))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldCalculateMonthlyCost() {
        when(repository.save(any(RecurringChargeModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var monthly = service.createCharge(USER_ID, "Monthly", null, 3000L, Frequency.MONTHLY,
            1, null, null, null, null, null, null);
        assertThat(RecurringChargeService.monthlyCostCents(monthly)).isEqualTo(3000L);

        var quarterly = service.createCharge(USER_ID, "Quarterly", null, 9000L, Frequency.QUARTERLY,
            1, null, null, null, null, null, null);
        assertThat(RecurringChargeService.monthlyCostCents(quarterly)).isEqualTo(3000L);

        var annual = service.createCharge(USER_ID, "Annual", null, 12000L, Frequency.ANNUAL,
            1, 1, null, null, null, null, null);
        assertThat(RecurringChargeService.monthlyCostCents(annual)).isEqualTo(1000L);
    }
}
