package com.karar.desk.mapper;

import com.karar.desk.dto.response.ReminderResponse;
import com.karar.desk.entity.Reminder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfiguration.class)
public interface ReminderMapper {

    @Mapping(source = "agreement.id", target = "agreementId")
    @Mapping(source = "agreement.agreementNumber", target = "agreementNumber")
    ReminderResponse toResponse(Reminder reminder);
}
