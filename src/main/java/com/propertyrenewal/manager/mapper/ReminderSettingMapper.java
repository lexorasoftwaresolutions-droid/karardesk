package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.response.ReminderSettingResponse;
import com.propertyrenewal.manager.dto.response.ReminderDayScheduleResponse;
import com.propertyrenewal.manager.entity.ReminderDaySchedule;
import com.propertyrenewal.manager.entity.ReminderSetting;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Mapper(config = MapStructConfiguration.class)
public interface ReminderSettingMapper {

    @Mapping(target = "deliveryProvider", ignore = true)
    @Mapping(target = "whatsappSenderMobile", source = "whatsappSenderMobile")
    ReminderSettingResponse toResponse(ReminderSetting setting);

    ReminderDayScheduleResponse toResponse(ReminderDaySchedule schedule);

    /** Longest lead time first (60, 30, 15) so the screen shows them in a natural order. */
    default List<Integer> sortDaysDescending(Collection<Integer> reminderDays) {
        if (reminderDays == null) {
            return List.of();
        }
        return reminderDays.stream().sorted(Comparator.reverseOrder()).toList();
    }
}
