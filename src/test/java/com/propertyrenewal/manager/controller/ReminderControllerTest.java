package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.response.ReminderResponse;
import com.propertyrenewal.manager.enums.ReminderChannel;
import com.propertyrenewal.manager.enums.ReminderStatus;
import com.propertyrenewal.manager.service.ReminderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReminderControllerTest {

    @Mock
    private ReminderService reminderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new ReminderController(reminderService));
    }

    @Test
    void listReturnsReminders() throws Exception {
        when(reminderService.listReminders(null)).thenReturn(List.of(
                new ReminderResponse(1L, 9L, "AG-0009", 30, LocalDate.of(2026, 10, 1), ReminderChannel.WHATSAPP, ReminderStatus.SENT)));

        mockMvc.perform(get("/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].agreementNumber").value("AG-0009"))
                .andExpect(jsonPath("$.data[0].daysBeforeExpiry").value(30))
                .andExpect(jsonPath("$.data[0].status").value("SENT"));
    }

    @Test
    void processNowReportsHowManyWereCreated() throws Exception {
        when(reminderService.processRemindersNow()).thenReturn(2);

        mockMvc.perform(post("/reminders/process-now"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(2))
                .andExpect(jsonPath("$.message").value("2 reminder(s) created"));
    }
}
