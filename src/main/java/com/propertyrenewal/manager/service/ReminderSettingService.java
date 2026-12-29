package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.ReminderSettingRequest;
import com.propertyrenewal.manager.dto.response.ReminderSettingResponse;

import java.util.List;

public interface ReminderSettingService {

    List<ReminderSettingResponse> getSettings(Long organizationId);

    ReminderSettingResponse updateSettings(ReminderSettingRequest request);
}
