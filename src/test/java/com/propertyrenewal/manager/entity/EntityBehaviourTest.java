package com.propertyrenewal.manager.entity;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.enums.SchedulerFrequency;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Entities are mostly plain getters/setters; these cover the ones with behaviour and the shared audit base. */
class EntityBehaviourTest {

    @Test
    void settingAddressLinksBothSidesOfTheRelationship() {
        Client client = new Client();
        ClientAddress address = new ClientAddress();

        client.setAddress(address);

        assertThat(client.getAddress()).isSameAs(address);
        assertThat(address.getClient()).isSameAs(client);
    }

    @Test
    void settingNullAddressIsAllowed() {
        Client client = TestData.client(1L);
        client.setAddress(null);
        assertThat(client.getAddress()).isNull();
    }

    @Test
    void defaultReminderSettingRemindsSixtyThirtyAndFifteenDaysBeforeAtNineDaily() {
        ReminderSetting setting = ReminderSetting.createDefault(7L);
        assertThat(setting.isWhatsappEnabled()).isTrue();
        assertThat(setting.getWhatsappCountryCode()).isEqualTo("91");
        assertThat(setting.getWhatsappTemplateLanguage()).isEqualTo("en");
        assertThat(setting.getWhatsappTemplateName()).isNull();

        assertThat(setting.getOrganizationId()).isEqualTo(7L);
        assertThat(setting.isEnabled()).isTrue();
        assertThat(setting.getSchedulerFrequency()).isEqualTo(SchedulerFrequency.DAILY);
        assertThat(setting.getRunTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(setting.getRunDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(setting.getReminderDays()).containsExactlyInAnyOrder(60, 30, 15);
    }

    @Test
    void tenantAndAuditFieldsAreStoredOnEveryRecord() {
        Property property = TestData.property(5L, TestData.client(1L));

        assertThat(property.getId()).isEqualTo(5L);
        assertThat(property.getOrganizationId()).isEqualTo(TestData.ORGANIZATION_ID);
        assertThat(property.getCreatedBy()).isEqualTo("creator");
        assertThat(property.getCreatedAt()).isEqualTo(TestData.AUDIT_TIME);
        assertThat(property.getModifiedBy()).isEqualTo("editor");
        assertThat(property.getModifiedAt()).isEqualTo(TestData.AUDIT_TIME);
    }

    @Test
    void newUserIsActiveByDefaultAndStartsWithNoPermissions() {
        AppUser user = new AppUser();
        assertThat(user.isActive()).isTrue();
        assertThat(user.getPermissions()).isEmpty();
        assertThat(TestData.appUser(3L, RoleType.VIEWER).getRole().getName()).isEqualTo(RoleType.VIEWER);
    }

    @Test
    void remainingEntitiesHoldTheirValues() {
        Organization organization = new Organization();
        organization.setName("Acme");
        CodeSequence sequence = new CodeSequence();
        sequence.setOrganizationId(1L);
        sequence.setSequenceName("CLIENT");
        sequence.setNextValue(5);
        Reminder reminder = new Reminder();
        reminder.setDaysBeforeExpiry(30);
        reminder.setFailureReason("boom");
        Agreement agreement = TestData.agreement(9L, TestData.property(2L, TestData.client(1L)),
                java.time.LocalDate.of(2026, 1, 1), java.time.LocalDate.of(2026, 11, 30));
        agreement.setRenewedFromAgreementId(4L);

        assertThat(organization.getName()).isEqualTo("Acme");
        assertThat(sequence.getNextValue()).isEqualTo(5);
        assertThat(sequence.getSequenceName()).isEqualTo("CLIENT");
        assertThat(reminder.getDaysBeforeExpiry()).isEqualTo(30);
        assertThat(reminder.getFailureReason()).isEqualTo("boom");
        assertThat(agreement.getRenewedFromAgreementId()).isEqualTo(4L);
    }
}
