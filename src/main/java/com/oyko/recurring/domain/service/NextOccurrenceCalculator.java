package com.oyko.recurring.domain.service;

import com.oyko.recurring.domain.entity.Frequency;

import java.time.LocalDate;
import java.time.YearMonth;

public class NextOccurrenceCalculator {

    public static LocalDate calculate(Frequency frequency, Integer dayOfMonth, Integer monthOfYear, LocalDate from) {
        if (from == null) {
            from = LocalDate.now();
        }
        if (dayOfMonth == null) {
            dayOfMonth = from.getDayOfMonth();
        }

        return switch (frequency) {
            case MONTHLY -> nextMonthly(dayOfMonth, from);
            case QUARTERLY -> nextPeriodic(dayOfMonth, from, 3);
            case SEMI_ANNUAL -> nextPeriodic(dayOfMonth, from, 6);
            case ANNUAL -> nextAnnual(dayOfMonth, monthOfYear, from);
        };
    }

    private static LocalDate nextMonthly(int dayOfMonth, LocalDate from) {
        LocalDate candidate = withSafeDay(from.getYear(), from.getMonthValue(), dayOfMonth);
        if (!candidate.isBefore(from)) {
            return candidate;
        }
        var next = from.plusMonths(1);
        return withSafeDay(next.getYear(), next.getMonthValue(), dayOfMonth);
    }

    private static LocalDate nextPeriodic(int dayOfMonth, LocalDate from, int periodMonths) {
        LocalDate candidate = withSafeDay(from.getYear(), from.getMonthValue(), dayOfMonth);
        if (!candidate.isBefore(from)) {
            return candidate;
        }
        var next = from.plusMonths(periodMonths);
        return withSafeDay(next.getYear(), next.getMonthValue(), dayOfMonth);
    }

    private static LocalDate nextAnnual(int dayOfMonth, Integer monthOfYear, LocalDate from) {
        if (monthOfYear == null) {
            monthOfYear = from.getMonthValue();
        }
        LocalDate candidate = withSafeDay(from.getYear(), monthOfYear, dayOfMonth);
        if (!candidate.isBefore(from)) {
            return candidate;
        }
        return withSafeDay(from.getYear() + 1, monthOfYear, dayOfMonth);
    }

    private static LocalDate withSafeDay(int year, int month, int day) {
        int maxDay = YearMonth.of(year, month).lengthOfMonth();
        return LocalDate.of(year, month, Math.min(day, maxDay));
    }

    private NextOccurrenceCalculator() {
    }
}
