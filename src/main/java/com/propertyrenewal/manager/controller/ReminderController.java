package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.ReminderResponse;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.ReminderService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    @PreAuthorize(AccessRules.READ_REMINDERS)
    public ApiResponse<List<ReminderResponse>> listReminders(
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(reminderService.listReminders(organizationId));
    }

    @PostMapping("/process-now")
    @PreAuthorize(AccessRules.MODIFY_REMINDERS)
    public ApiResponse<Integer> processRemindersNow() {
        int createdCount = reminderService.processRemindersNow();
        return ApiResponse.of(createdCount, createdCount + " reminder(s) created");
    }
}
