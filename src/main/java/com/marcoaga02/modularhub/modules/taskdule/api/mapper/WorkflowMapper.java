package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Comparator;
import java.util.List;

@Mapper(componentModel = "spring")
public interface WorkflowMapper {

    default WorkflowResponseDTO toDto(List<WorkflowState> states) {
        return new WorkflowResponseDTO()
                .states(states.stream().map(this::toStateDto).toList())
                .transitions(states.stream().flatMap(source -> source.getTargets().stream()
                        .sorted(Comparator.comparingInt(WorkflowState::getPosition))
                        .map(target -> toTransitionDto(source, target)))
                        .toList());
    }

    @Mapping(source = "uuid", target = "id")
    WorkflowStateResponseDTO toStateDto(WorkflowState state);

    @Mapping(source = "source.uuid", target = "from")
    @Mapping(source = "target.uuid", target = "to")
    WorkflowTransitionDTO toTransitionDto(WorkflowState source, WorkflowState target);

}
