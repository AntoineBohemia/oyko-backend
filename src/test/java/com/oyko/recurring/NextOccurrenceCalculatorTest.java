package com.oyko.recurring;

import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.recurring.domain.service.NextOccurrenceCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class NextOccurrenceCalculatorTest {

    @Test
    void shouldCalculateMonthlySimple() {
        var from = LocalDate.of(2026, 5, 10);
        var result = NextOccurrenceCalculator.calculate(Frequency.MONTHLY, 15, null, from);
        assertThat(result).isEqualTo(LocalDate.of(2026, 5, 15));
    }

    @Test
    void shouldCalculateMonthlyWhenDayPassed() {
        var from = LocalDate.of(2026, 5, 20);
        var result = NextOccurrenceCalculator.calculate(Frequency.MONTHLY, 15, null, from);
        assertThat(result).isEqualTo(LocalDate.of(2026, 6, 15));
    }

    @Test
    void shouldHandleDay31InFebruary() {
        var from = LocalDate.of(2026, 2, 1);
        var result = NextOccurrenceCalculator.calculate(Frequency.MONTHLY, 31, null, from);
        assertThat(result).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void shouldCalculateQuarterly() {
        var from = LocalDate.of(2026, 5, 20);
        var result = NextOccurrenceCalculator.calculate(Frequency.QUARTERLY, 15, null, from);
        assertThat(result).isEqualTo(LocalDate.of(2026, 8, 15));
    }

    @Test
    void shouldCalculateSemiAnnual() {
        var from = LocalDate.of(2026, 5, 20);
        var result = NextOccurrenceCalculator.calculate(Frequency.SEMI_ANNUAL, 15, null, from);
        assertThat(result).isEqualTo(LocalDate.of(2026, 11, 15));
    }

    @Test
    void shouldCalculateAnnual() {
        var from = LocalDate.of(2026, 5, 10);
        var result = NextOccurrenceCalculator.calculate(Frequency.ANNUAL, 15, 3, from);
        assertThat(result).isEqualTo(LocalDate.of(2027, 3, 15));
    }

    @Test
    void shouldCalculateAnnualSameYear() {
        var from = LocalDate.of(2026, 3, 10);
        var result = NextOccurrenceCalculator.calculate(Frequency.ANNUAL, 15, 6, from);
        assertThat(result).isEqualTo(LocalDate.of(2026, 6, 15));
    }
}
