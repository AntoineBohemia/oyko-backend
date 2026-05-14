package com.oyko.transaction.domain.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public class PeriodResolver {

    public record DateRange(LocalDate start, LocalDate end) {
    }

    public static DateRange resolve(String period) {
        if (period == null || period.isBlank() || "all".equals(period)) {
            return new DateRange(null, null);
        }

        var today = LocalDate.now();

        return switch (period) {
            case "this-week" -> new DateRange(
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            );
            case "this-month" -> new DateRange(
                today.withDayOfMonth(1),
                today.with(TemporalAdjusters.lastDayOfMonth())
            );
            case "last-month" -> {
                var lastMonth = today.minusMonths(1);
                yield new DateRange(
                    lastMonth.withDayOfMonth(1),
                    lastMonth.with(TemporalAdjusters.lastDayOfMonth())
                );
            }
            default -> new DateRange(null, null);
        };
    }

    private PeriodResolver() {
    }
}
