package com.karar.desk.controller;

import com.karar.desk.dto.request.ReminderSettingRequest;
import com.karar.desk.dto.response.ApiResponse;
import com.karar.desk.dto.response.ReminderSettingResponse;
import com.karar.desk.security.AccessRules;
import com.karar.desk.service.ReminderSettingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/settings/reminders")
public class ReminderSettingController {

    private final ReminderSettingService reminderSettingService;

    public ReminderSettingController(ReminderSettingService reminderSettingService) {
        this.reminderSettingService = reminderSettingService;
    }

    @GetMapping
    @PreAuthorize(AccessRules.READ_REMINDERS)
    public ApiResponse<List<ReminderSettingResponse>> getSettings(
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(reminderSettingService.getSettings(organizationId));
    }

    @PutMapping
    @PreAuthorize(AccessRules.ADMIN_ONLY)
    public ApiResponse<ReminderSettingResponse> updateSettings(@Valid @RequestBody ReminderSettingRequest request) {
        return ApiResponse.of(reminderSettingService.updateSettings(request), "Reminder settings saved");
    }
}
