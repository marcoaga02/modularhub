package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateTranslationDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowStateTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowNode;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Mapper(componentModel = "spring")
public interface WorkflowMapper {

    default WorkflowResponseDTO toDto(List<WorkflowState> states, Map<String, Long> taskCounts) {
        return new WorkflowResponseDTO()
                .states(states.stream()
                        .map(state -> toStateDto(state, taskCounts.getOrDefault(state.getUuid(), 0L)))
                        .toList())
                .transitions(toTransitionDtos(states));
    }

    @Mapping(source = "state.uuid", target = "id")
    WorkflowStateResponseDTO toStateDto(WorkflowState state, long taskCount);

    default DefaultWorkflowResponseDTO toDefaultDto(List<DefaultWorkflowState> states) {
        return new DefaultWorkflowResponseDTO()
                .states(states.stream().map(this::toDefaultStateDto).toList())
                .transitions(toTransitionDtos(states));
    }

    @Mapping(source = "uuid", target = "id")
    DefaultWorkflowStateResponseDTO toDefaultStateDto(DefaultWorkflowState state);

    DefaultWorkflowStateTranslation toTranslation(DefaultWorkflowStateTranslationDTO dto);

    default List<WorkflowTransitionDTO> toTransitionDtos(List<? extends WorkflowNode<?>> states) {
        return states.stream().flatMap(source -> source.getTargets().stream()
                        .sorted(Comparator.comparingInt(WorkflowNode::getPosition))
                        .map(target -> toTransitionDto(source, target)))
                .toList();
    }

    @Mapping(source = "source.uuid", target = "from")
    @Mapping(source = "target.uuid", target = "to")
    WorkflowTransitionDTO toTransitionDto(WorkflowNode<?> source, WorkflowNode<?> target);

}
