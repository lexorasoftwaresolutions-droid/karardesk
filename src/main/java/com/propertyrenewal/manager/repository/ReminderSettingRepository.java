package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.ReminderSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReminderSettingRepository extends JpaRepository<ReminderSetting, Long> {

    List<ReminderSetting> findByOrganizationId(Long organizationId);

    List<ReminderSetting> findByEnabledTrue();

    Optional<ReminderSetting> findByIdAndOrganizationId(Long id, Long organizationId);
}
