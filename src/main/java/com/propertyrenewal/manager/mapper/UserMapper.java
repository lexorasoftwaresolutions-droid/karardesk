package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.response.UserResponse;
import com.propertyrenewal.manager.entity.AppUser;
import com.propertyrenewal.manager.entity.Permission;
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
