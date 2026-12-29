package com.karar.desk.service;

import com.karar.desk.dto.response.DashboardResponse;

public interface DashboardService {

    DashboardResponse getSummary(Long organizationId);
}
