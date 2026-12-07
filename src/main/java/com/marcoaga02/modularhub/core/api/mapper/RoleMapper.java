package com.marcoaga02.modularhub.core.api.mapper;

import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RoleMapper {

    @Mapping(source = "uuid", target = "id")
    RoleSummaryDTO toSummary(Role role);

    @Mapping(source = "uuid", target = "id")
    RoleResponseDTO toResponse(Role role);

    @Mapping(target = "code", ignore = true)
    Role updateEntity(RoleRequestDTO dto, @MappingTarget Role role);

}
