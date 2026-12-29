package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.response.DashboardResponse;

public interface DashboardService {

    DashboardResponse getSummary(Long organizationId);
}
