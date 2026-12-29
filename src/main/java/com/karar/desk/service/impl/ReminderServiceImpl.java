package com.karar.desk.service.impl;

import com.karar.desk.dto.response.ReminderResponse;
import com.karar.desk.mapper.ReminderMapper;
import com.karar.desk.repository.ReminderRepository;
import com.karar.desk.security.CurrentUserProvider;
import com.karar.desk.service.ReminderProcessingService;
import com.karar.desk.service.ReminderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReminderServiceImpl implements ReminderService {

    private final ReminderRepository reminderRepository;
    private final ReminderMapper reminderMapper;
    private final ReminderProcessingService reminderProcessingService;
    private final CurrentUserProvider currentUserProvider;
    private final Clock clock;

    public ReminderServiceImpl(ReminderRepository reminderRepository, ReminderMapper reminderMapper,
                               ReminderProcessingService reminderProcessingService,
                               CurrentUserProvider currentUserProvider, Clock clock) {
        this.reminderRepository = reminderRepository;
        this.reminderMapper = reminderMapper;
        this.reminderProcessingService = reminderProcessingService;
        this.currentUserProvider = currentUserProvider;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReminderResponse> listReminders(Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        return reminderRepository.findAllOfOrganization(organizationId).stream()
                .map(reminderMapper::toResponse)
                .toList();
    }

    @Override
    public int processRemindersNow() {
        return reminderProcessingService.processOrganization(currentUserProvider.getOrganizationId(), LocalDate.now(clock));
    }
}
