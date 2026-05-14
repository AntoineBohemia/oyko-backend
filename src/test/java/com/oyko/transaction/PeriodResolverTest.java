package com.oyko.transaction;

import com.oyko.transaction.domain.service.PeriodResolver;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PeriodResolverTest {

    @Test
    void shouldResolveThisWeek() {
        var range = PeriodResolver.resolve("this-week");
        assertThat(range.start()).isNotNull();
        assertThat(range.end()).isNotNull();
        assertThat(range.start().getDayOfWeek().getValue()).isEqualTo(1); // Monday
        assertThat(range.end().getDayOfWeek().getValue()).isEqualTo(7); // Sunday
    }

    @Test
    void shouldResolveThisMonth() {
        var range = PeriodResolver.resolve("this-month");
        assertThat(range.start().getDayOfMonth()).isEqualTo(1);
        assertThat(range.end().getDayOfMonth()).isEqualTo(range.end().lengthOfMonth());
    }

    @Test
    void shouldResolveLastMonth() {
        var range = PeriodResolver.resolve("last-month");
        assertThat(range.start().getDayOfMonth()).isEqualTo(1);
        assertThat(range.end().getDayOfMonth()).isEqualTo(range.end().lengthOfMonth());
        assertThat(range.start().getMonthValue()).isNotEqualTo(java.time.LocalDate.now().getMonthValue());
    }

    @Test
    void shouldResolveAll() {
        var range = PeriodResolver.resolve("all");
        assertThat(range.start()).isNull();
        assertThat(range.end()).isNull();
    }
}
