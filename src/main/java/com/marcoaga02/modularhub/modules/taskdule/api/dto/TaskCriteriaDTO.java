package com.marcoaga02.modularhub.modules.taskdule.api.dto;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
public class TaskCriteriaDTO {

    private List<String> stateIds;

    private List<TaskPriorityDTO> priorities;

    private String text;

    private List<String> assigneeIds;

    private Boolean unassigned;

}
