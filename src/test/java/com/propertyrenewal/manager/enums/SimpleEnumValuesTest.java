package com.propertyrenewal.manager.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** The front-end sends and reads these exact names, so changing one is a breaking change. */
class SimpleEnumValuesTest {

    @Test
    void valuesMatchTheFrontEndContract() {
        assertThat(PropertyType.values()).extracting(Enum::name).containsExactly("FLAT", "SHOP", "OFFICE", "OTHER");
        assertThat(JurisdictionType.values()).extracting(Enum::name).containsExactly("CORPORATION", "NON_CORPORATION");
        assertThat(AgreementType.values()).extracting(Enum::name).containsExactly("NEW", "RENEWAL");
        assertThat(ReminderChannel.values()).extracting(Enum::name).containsExactly("WHATSAPP");
        assertThat(ReminderStatus.values()).extracting(Enum::name).containsExactly("PENDING", "SENT", "FAILED");
        assertThat(SchedulerFrequency.values()).extracting(Enum::name).containsExactly("HOURLY", "DAILY", "WEEKLY");
    }
}
