package com.oyko.patrimony;

import com.oyko.patrimony.converter.InvestmentConverter;
import com.oyko.patrimony.data.model.InvestmentModel;
import com.oyko.patrimony.data.repository.InvestmentRepository;
import com.oyko.patrimony.domain.entity.AssetType;
import com.oyko.patrimony.domain.service.InvestmentService;
import com.oyko.shared.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvestmentServiceTest {

    private InvestmentRepository repository;
    private InvestmentService service;

    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        repository = mock(InvestmentRepository.class);
        service = new InvestmentService(repository, new InvestmentConverter());
    }

    @Test
    void shouldCreateInvestment() {
        when(repository.save(any(InvestmentModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var investment = service.createInvestment(
            USER_ID, "Apple Inc", AssetType.STOCK, "AAPL", "Degiro",
            BigDecimal.valueOf(10), 15000L, null, 180000L, null, null);

        assertThat(investment.name()).isEqualTo("Apple Inc");
        assertThat(investment.assetType()).isEqualTo(AssetType.STOCK);
        assertThat(investment.currentValueCents()).isEqualTo(180000L);
    }

    @Test
    void shouldCalculatePositiveGain() {
        when(repository.save(any(InvestmentModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var inv = service.createInvestment(
            USER_ID, "ETF World", AssetType.ETF, null, "Boursorama",
            BigDecimal.valueOf(5), 10000L, null, 60000L, null, null);

        long purchase = InvestmentService.purchaseValueCents(inv);
        assertThat(purchase).isEqualTo(50000L);
        assertThat(inv.currentValueCents() - purchase).isEqualTo(10000L);
    }

    @Test
    void shouldCalculateNegativeGain() {
        when(repository.save(any(InvestmentModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var inv = service.createInvestment(
            USER_ID, "Crypto", AssetType.CRYPTO, "BTC", "Binance",
            BigDecimal.valueOf(1), 5000000L, null, 4000000L, null, null);

        long purchase = InvestmentService.purchaseValueCents(inv);
        assertThat(inv.currentValueCents() - purchase).isEqualTo(-1000000L);
    }

    @Test
    void shouldSoftDeleteInvestment() {
        var model = new InvestmentModel(UUID.randomUUID(), USER_ID, "Test", "STOCK", 100000L);
        when(repository.findByIdAndUserId(model.getId(), USER_ID)).thenReturn(Optional.of(model));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteInvestment(USER_ID, model.getId());

        assertThat(model.getDeletedAt()).isNotNull();
        verify(repository).save(model);
    }

    @Test
    void shouldThrowNotFound_whenInvestmentNotOwned() {
        UUID fakeId = UUID.randomUUID();
        when(repository.findByIdAndUserId(fakeId, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteInvestment(USER_ID, fakeId))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldUsePurchaseAmountWhenNoQuantity() {
        when(repository.save(any(InvestmentModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var inv = service.createInvestment(
            USER_ID, "Immobilier", AssetType.REAL_ESTATE, null, null,
            null, null, 20000000L, 25000000L, null, null);

        assertThat(InvestmentService.purchaseValueCents(inv)).isEqualTo(20000000L);
    }
}
