package com.marcoaga02.modularhub.modules.taskflow.api.mapper;

import com.marcoaga02.modularhub.modules.taskflow.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskflow.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskflow.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskflow.domain.model.Project;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProjectMapper {

    @Mapping(source = "uuid", target = "id")
    ProjectResponseDTO toDto(Project project);

    @Mapping(target = "createdOn", ignore = true)
    @Mapping(target = "updatedOn", ignore = true)
    @Mapping(target = "deletedOn", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deletedBy", ignore = true)
    Project updateEntity(ProjectCreateRequestDTO dto, @MappingTarget Project project);

    @Mapping(target = "createdOn", ignore = true)
    @Mapping(target = "updatedOn", ignore = true)
    @Mapping(target = "deletedOn", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deletedBy", ignore = true)
    @Mapping(target = "code", ignore = true)
    Project updateEntity(ProjectUpdateRequestDTO dto, @MappingTarget Project project);

}
