package com.propertyrenewal.manager.enums;

import java.time.LocalDate;

public enum AgreementStatus {
    ACTIVE, RENEWAL_DUE, EXPIRED;

    public static final int RENEWAL_DUE_WINDOW_DAYS = 60;

    /** The status is never stored; it is always worked out from the end date. */
    public static AgreementStatus resolve(LocalDate endDate, LocalDate today) {
        if (endDate.isBefore(today)) {
            return EXPIRED;
        }
        if (!endDate.isAfter(today.plusDays(RENEWAL_DUE_WINDOW_DAYS))) {
            return RENEWAL_DUE;
        }
        return ACTIVE;
    }
}
