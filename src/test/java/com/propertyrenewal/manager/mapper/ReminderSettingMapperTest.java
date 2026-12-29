package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.response.ReminderSettingResponse;
import com.propertyrenewal.manager.entity.ReminderSetting;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderSettingMapperTest {

    private final ReminderSettingMapper mapper = Mappers.getMapper(ReminderSettingMapper.class);

    @Test
    void reminderDaysComeBackLongestFirst() {
        ReminderSetting setting = ReminderSetting.createDefault(7L);
        TestData.stampAudit(setting, 1L);

        ReminderSettingResponse response = mapper.toResponse(setting);

        assertThat(response.reminderDays()).containsExactly(60, 30, 15);
        assertThat(response.reminderSchedules()).extracting("daysBeforeExpiry").containsExactly(60, 30, 15);
        assertThat(response.reminderSchedules()).extracting("runTime")
                .containsOnly(java.time.LocalTime.of(9, 0));
        assertThat(response.enabled()).isTrue();
        assertThat(response.schedulerFrequency()).isEqualTo(setting.getSchedulerFrequency());
        assertThat(response.createdBy()).isEqualTo("creator");
    }

    @Test
    void sortHelperHandlesNullAndEmpty() {
        assertThat(mapper.sortDaysDescending(null)).isEmpty();
        assertThat(mapper.sortDaysDescending(Set.of())).isEmpty();
        assertThat(mapper.sortDaysDescending(List.of(15, 60))).containsExactly(60, 15);
    }


    @Test
    void whatsappSettingsAreMappedAndTheDeliveryProviderIsLeftForTheService() {
        ReminderSetting setting = ReminderSetting.createDefault(7L);
        setting.setWhatsappTemplateName("renewal_reminder");
        setting.setWhatsappSenderMobile("447700900123");
        TestData.stampAudit(setting, 1L);

        ReminderSettingResponse response = mapper.toResponse(setting);

        assertThat(response.whatsappEnabled()).isTrue();
        assertThat(response.whatsappCountryCode()).isEqualTo("91");
        assertThat(response.whatsappTemplateName()).isEqualTo("renewal_reminder");
        assertThat(response.whatsappTemplateLanguage()).isEqualTo("en");
        assertThat(response.whatsappSenderMobile()).isEqualTo("447700900123");
        assertThat(response.deliveryProvider()).isNull();
        assertThat(ReminderSettingResponse.withDeliveryProvider(response, "LOGGING").deliveryProvider()).isEqualTo("LOGGING");
    }
}
