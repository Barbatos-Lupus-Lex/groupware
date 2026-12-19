package com.groupware.document.service.box;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

record WaitingDays(long days, boolean delayed) {

    private static final long DELAY_THRESHOLD_DAYS = 3;

    static WaitingDays between(LocalDateTime arrivedAt, LocalDate today) {
        long days = ChronoUnit.DAYS.between(arrivedAt.toLocalDate(), today);
        return new WaitingDays(days, days >= DELAY_THRESHOLD_DAYS);
    }
}
