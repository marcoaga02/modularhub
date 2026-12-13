package com.marcoaga02.modularhub.core.api.mapper;

import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.domain.model.Role;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RoleMapper {

    @Mapping(source = "uuid", target = "id")
    RoleSummaryDTO toSummary(Role role);

    @Mapping(source = "uuid", target = "id")
    @Mapping(target = "userCount", ignore = true)
    RoleResponseDTO toResponse(Role role);

    @Mapping(target = "code", ignore = true)
    Role updateEntity(RoleCreateRequestDTO dto, @MappingTarget Role role);

    @Mapping(target = "code", ignore = true)
    @Mapping(target = "namespace", ignore = true)
    Role updateEntity(RoleUpdateRequestDTO dto, @MappingTarget Role role);

}
