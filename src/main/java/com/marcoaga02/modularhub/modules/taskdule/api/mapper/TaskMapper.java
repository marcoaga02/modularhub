package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TaskMapper {

    @Mapping(source = "uuid", target = "id")
    @Mapping(source = "task", target = "key", qualifiedByName = "key")
    TaskResponseDTO toDto(Task task);

    @Mapping(source = "uuid", target = "id")
    TaskStateResponseDTO toStateDto(WorkflowState state);

    @Mapping(source = "uuid", target = "userId")
    TaskAssigneeResponseDTO toAssigneeDto(User user);

    @Mapping(target = "priority", defaultValue = "MEDIUM")
    @Mapping(target = "project", ignore = true)
    @Mapping(target = "number", ignore = true)
    @Mapping(target = "state", ignore = true)
    @Mapping(target = "assignee", ignore = true)
    @Mapping(target = "rank", ignore = true)
    @Mapping(target = "createdOn", ignore = true)
    @Mapping(target = "updatedOn", ignore = true)
    @Mapping(target = "deletedOn", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deletedBy", ignore = true)
    Task toEntity(TaskCreateRequestDTO dto);

    @Named("key")
    default String key(Task task) {
        return task.getProject().getCode() + "-" + task.getNumber();
    }

}
