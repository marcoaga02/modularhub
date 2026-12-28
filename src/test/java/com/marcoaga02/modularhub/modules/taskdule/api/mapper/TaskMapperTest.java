package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;

class TaskMapperTest {

    private final TaskMapper mapper = new TaskMapperImpl();

    @Nested
    class ToDto {

        @Test
        void toDto_shouldExposeUuidAsId() {
            Task task = alphaTask();

            assertThat(mapper.toDto(task).getId()).isEqualTo(task.getUuid());
        }

        @Test
        void toDto_shouldComposeTheKeyFromTheProjectCodeAndTheNumber() {
            assertThat(mapper.toDto(alphaTask()).getKey()).isEqualTo("ALPHA-7");
        }

        @Test
        void toDto_shouldCopyNameDescriptionAndPriority() {
            Task task = alphaTask();
            task.setDescription("Details");
            task.setPriority(TaskPriority.HIGHEST);

            assertThat(mapper.toDto(task))
                    .extracting(TaskResponseDTO::getName, TaskResponseDTO::getDescription, TaskResponseDTO::getPriority)
                    .containsExactly("task-ALPHA-7", "Details", TaskPriorityDTO.HIGHEST);
        }

        @Test
        void toDto_shouldExposeTheStateWithItsUuidAndName() {
            Task task = alphaTask();

            assertThat(mapper.toDto(task).getState())
                    .extracting(TaskStateResponseDTO::getId, TaskStateResponseDTO::getName)
                    .containsExactly(task.getState().getUuid(), "To Do");
        }

        @Test
        void toDto_shouldExposeTheAssigneeWithItsUuidAndNames() {
            User mario = user("mario", Language.IT);
            Task task = alphaTask();
            task.setAssignee(mario);

            assertThat(mapper.toDto(task).getAssignee())
                    .extracting(TaskAssigneeResponseDTO::getUserId, TaskAssigneeResponseDTO::getFirstname,
                            TaskAssigneeResponseDTO::getLastname, TaskAssigneeResponseDTO::getUsername)
                    .containsExactly(mario.getUuid(), "firstname-mario", "lastname-mario", "username-mario");
        }

        @Test
        void toDto_shouldLeaveTheAssigneeEmpty_whenTheTaskIsUnassigned() {
            assertThat(mapper.toDto(alphaTask()).getAssignee()).isNull();
        }

        @Test
        void toDto_shouldReturnNull_whenTaskIsNull() {
            assertThat(mapper.toDto(null)).isNull();
        }
    }

    @Nested
    class ToStateDto {

        @Test
        void toStateDto_shouldReturnNull_whenStateIsNull() {
            assertThat(mapper.toStateDto(null)).isNull();
        }
    }

    @Nested
    class ToEntity {

        @Test
        void toEntity_shouldCopyNameDescriptionAndPriority() {
            Task task = mapper.toEntity(new TaskCreateRequestDTO().name("Login").description("Details")
                    .priority(TaskPriorityDTO.LOW));

            assertThat(task)
                    .extracting(Task::getName, Task::getDescription, Task::getPriority)
                    .containsExactly("Login", "Details", TaskPriority.LOW);
        }

        @Test
        void toEntity_shouldUseMediumPriority_whenThePriorityIsMissing() {
            assertThat(mapper.toEntity(new TaskCreateRequestDTO().name("Login")).getPriority())
                    .isEqualTo(TaskPriority.MEDIUM);
        }

        @Test
        void toEntity_shouldReturnNull_whenRequestIsNull() {
            assertThat(mapper.toEntity(null)).isNull();
        }
    }

    private static Task alphaTask() {
        WorkflowState todo = state(project("ALPHA"), "To Do", 0);
        return task(todo, 7, "001000");
    }
}
