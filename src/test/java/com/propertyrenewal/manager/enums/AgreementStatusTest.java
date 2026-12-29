package com.propertyrenewal.manager.enums;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AgreementStatusTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 1);

    @Test
    void agreementThatEndedYesterdayIsExpired() {
        assertThat(AgreementStatus.resolve(TODAY.minusDays(1), TODAY)).isEqualTo(AgreementStatus.EXPIRED);
    }

    @Test
    void agreementEndingTodayIsStillRenewalDue() {
        assertThat(AgreementStatus.resolve(TODAY, TODAY)).isEqualTo(AgreementStatus.RENEWAL_DUE);
    }

    @Test
    void agreementEndingExactlyAtTheWindowEdgeIsRenewalDue() {
        assertThat(AgreementStatus.resolve(TODAY.plusDays(60), TODAY)).isEqualTo(AgreementStatus.RENEWAL_DUE);
    }

    @Test
    void agreementEndingAfterTheWindowIsActive() {
        assertThat(AgreementStatus.resolve(TODAY.plusDays(61), TODAY)).isEqualTo(AgreementStatus.ACTIVE);
    }
}
