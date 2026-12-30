package com.dueping.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public final class DateUtils {

    public static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DateUtils() {
    }

    public static LocalDate today() {
        return LocalDate.now(INDIA_ZONE);
    }

    public static String formatDisplay(LocalDate date) {
        return date == null ? "" : date.format(DISPLAY_DATE);
    }

    public static long daysOverdue(LocalDate dueDate) {
        if (dueDate == null) {
            return 0;
        }
        LocalDate now = today();
        return now.isAfter(dueDate) ? ChronoUnit.DAYS.between(dueDate, now) : 0;
    }

    public static Instant startOfCurrentMonth() {
        return YearMonth.now(INDIA_ZONE).atDay(1).atStartOfDay(INDIA_ZONE).toInstant();
    }

    public static Instant startOfNextMonth() {
        return YearMonth.now(INDIA_ZONE).plusMonths(1).atDay(1).atStartOfDay(INDIA_ZONE).toInstant();
    }
}
