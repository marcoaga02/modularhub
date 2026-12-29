package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDetailResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskUserResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TaskMapper {

    @Mapping(source = "uuid", target = "id")
    @Mapping(source = "task", target = "key", qualifiedByName = "key")
    TaskResponseDTO toDto(Task task);

    @Mapping(source = "task.uuid", target = "id")
    @Mapping(source = "task", target = "key", qualifiedByName = "key")
    @Mapping(source = "task.createdOn", target = "createdOn")
    @Mapping(source = "author", target = "createdBy")
    @Mapping(source = "task.updatedOn", target = "updatedOn")
    @Mapping(source = "editor", target = "updatedBy")
    TaskDetailResponseDTO toDetailDto(Task task, User author, User editor);

    @Mapping(source = "uuid", target = "id")
    TaskStateResponseDTO toStateDto(WorkflowState state);

    @Mapping(source = "uuid", target = "userId")
    TaskUserResponseDTO toUserDto(User user);

    TaskPriority toPriority(TaskPriorityDTO priority);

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
