package com.karar.desk.mapper;

import com.karar.desk.dto.response.UserResponse;
import com.karar.desk.entity.AppUser;
import com.karar.desk.entity.Permission;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Mapper(config = MapStructConfiguration.class)
public interface UserMapper {

    @Mapping(source = "role.name", target = "role")
    @Mapping(target = "organizationName", ignore = true)
    UserResponse toResponse(AppUser user);

    default List<String> toPermissionCodes(Collection<Permission> permissions) {
        if (permissions == null) {
            return List.of();
        }
        return permissions.stream().map(permission -> permission.getCode().name()).sorted(Comparator.naturalOrder()).toList();
    }
}
