package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.response.ReminderResponse;
import com.propertyrenewal.manager.entity.Reminder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfiguration.class)
public interface ReminderMapper {

    @Mapping(source = "agreement.id", target = "agreementId")
    @Mapping(source = "agreement.agreementNumber", target = "agreementNumber")
    ReminderResponse toResponse(Reminder reminder);
}
