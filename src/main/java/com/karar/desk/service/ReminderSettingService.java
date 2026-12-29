package com.karar.desk.service;

import com.karar.desk.dto.request.ReminderSettingRequest;
import com.karar.desk.dto.response.ReminderSettingResponse;

import java.util.List;

public interface ReminderSettingService {

    List<ReminderSettingResponse> getSettings(Long organizationId);

    ReminderSettingResponse updateSettings(ReminderSettingRequest request);
}
