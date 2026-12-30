package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleSummaryDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProjectRoleMapper {

    @Mapping(source = "uuid", target = "id")
    ProjectRoleSummaryDTO toSummary(ProjectRole role);

    @Mapping(source = "role.uuid", target = "id")
    ProjectRoleResponseDTO toResponse(ProjectRole role, long memberCount);

    @Mapping(target = "code", ignore = true)
    ProjectRole updateEntity(ProjectRoleRequestDTO dto, @MappingTarget ProjectRole role);

}
