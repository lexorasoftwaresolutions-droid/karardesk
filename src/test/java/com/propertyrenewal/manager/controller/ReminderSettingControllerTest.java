package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.ReminderSettingRequest;
import com.propertyrenewal.manager.dto.response.ReminderSettingResponse;
import com.propertyrenewal.manager.enums.SchedulerFrequency;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.service.ReminderSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReminderSettingControllerTest {

    @Mock
    private ReminderSettingService reminderSettingService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new ReminderSettingController(reminderSettingService));
    }

    private ReminderSettingResponse settingResponse() {
        return new ReminderSettingResponse(11L, true, List.of(60, 30, 15), SchedulerFrequency.DAILY, LocalTime.of(9, 0),
                List.of(), 
                DayOfWeek.MONDAY, null, true, "91", "renewal_reminder", "en", "LOGGING", "system",
                Instant.parse("2026-01-01T00:00:00Z"), "admin", Instant.parse("2026-01-01T00:00:00Z"),
                "447700900123");
    }

    @Test
    void getReturnsTheSchedule() throws Exception {
        when(reminderSettingService.getSettings(42L)).thenReturn(List.of(settingResponse()));

        mockMvc.perform(get("/settings/reminders").param("organizationId", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(11))
                .andExpect(jsonPath("$.data[0].reminderDays[0]").value(60))
                .andExpect(jsonPath("$.data[0].schedulerFrequency").value("DAILY"))
                .andExpect(jsonPath("$.data[0].whatsappSenderMobile").value("447700900123"))
                .andExpect(jsonPath("$.data[0].modifiedBy").value("admin"));
        verify(reminderSettingService).getSettings(42L);
    }

    @Test
    void getWithoutOrganizationFilterPassesNull() throws Exception {
        when(reminderSettingService.getSettings(null)).thenReturn(List.of(settingResponse()));

        mockMvc.perform(get("/settings/reminders")).andExpect(status().isOk());

        verify(reminderSettingService).getSettings(null);
    }

    @Test
    void putAcceptsTheFrontEndsTimeFormatAndIgnoresReadOnlyFields() throws Exception {
        when(reminderSettingService.updateSettings(any(ReminderSettingRequest.class))).thenReturn(settingResponse());

        mockMvc.perform(put("/settings/reminders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"enabled":true,"reminderDays":[60,30,15],"schedulerFrequency":"WEEKLY","runTime":"08:30",
                         "runDayOfWeek":"FRIDAY","whatsappSenderMobile":"+44 7700 900123",
                         "createdBy":"someone","lastRunAt":null}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Reminder settings saved"));

        ArgumentCaptor<ReminderSettingRequest> captor = ArgumentCaptor.forClass(ReminderSettingRequest.class);
        verify(reminderSettingService).updateSettings(captor.capture());
        assertThat(captor.getValue().runTime()).isEqualTo(LocalTime.of(8, 30));
        assertThat(captor.getValue().runDayOfWeek()).isEqualTo(DayOfWeek.FRIDAY);
        assertThat(captor.getValue().reminderDays()).containsExactlyInAnyOrder(60, 30, 15);
        assertThat(captor.getValue().whatsappSenderMobile()).isEqualTo("+44 7700 900123");
    }

    @Test
    void putWithoutFrequencyReturns400() throws Exception {
        mockMvc.perform(put("/settings/reminders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"reminderDays\":[60]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Scheduler frequency is required"));
    }

    @Test
    void businessRuleMessageIsPassedToTheScreen() throws Exception {
        when(reminderSettingService.updateSettings(any(ReminderSettingRequest.class)))
                .thenThrow(new BusinessRuleException("Select at least one reminder day"));

        mockMvc.perform(put("/settings/reminders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"reminderDays\":[],\"schedulerFrequency\":\"HOURLY\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Select at least one reminder day"));
    }
}
