import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { Select } from 'primeng/select';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import {
  ProjectMemberResponse,
  ProjectResponse,
  TaskPriority,
  TaskResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import {
  TaskFormComponent,
  TaskFormConfig,
} from 'app/modules/taskdule/pages/task-form/task-form.component';
import {
  ADMIN_ROLE,
  MEMBER_PERMISSIONS,
  MEMBER_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('TaskFormComponent', () => {
  const CREATE = 'modules.taskdule.pages.task-form.create';
  const CANCEL = 'general.button.label.cancel';

  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'Website',
    code: 'WEB',
    role: MEMBER_ROLE,
    permissions: MEMBER_PERMISSIONS,
  };
  const anna: ProjectMemberResponse = {
    userId: 'anna-id' as UUID,
    firstname: 'Anna',
    lastname: 'Neri',
    username: 'anna',
    role: ADMIN_ROLE,
  };
  const mario: ProjectMemberResponse = {
    userId: 'mario-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'mario',
    role: MEMBER_ROLE,
  };
  const task: TaskResponse = {
    id: 'task-id' as UUID,
    key: 'WEB-1',
    name: 'Cookie banner',
    priority: TaskPriority.Medium,
    state: { id: 'todo-id' as UUID, name: 'To Do' },
  };

  let fixture: ComponentFixture<TaskFormComponent>;
  let ref: DynamicDialogRef;
  let closedWith: unknown[];
  let taskService: { createTask: ReturnType<typeof vi.fn> };
  let projectMemberService: { getMembers: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    taskService = { createTask: vi.fn().mockReturnValue(of(task)) };
    projectMemberService = { getMembers: vi.fn().mockReturnValue(of([anna, mario])) };

    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: DynamicDialogConfig, useValue: { data: { project } satisfies TaskFormConfig } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: AccountService, useValue: { account: signal({ username: 'mario' }) } },
        { provide: TaskService, useValue: taskService },
        { provide: ProjectMemberService, useValue: projectMemberService },
      ],
    });
    fixture = TestBed.createComponent(TaskFormComponent);
    await fixture.whenStable();
  });

  function form(): FormGroup {
    return fixture.debugElement
      .query(By.directive(FormGroupDirective))
      .injector.get(FormGroupDirective).form;
  }

  async function typeIn(field: string, text: string) {
    form().get(field)!.setValue(text);
    await fixture.whenStable();
  }

  function button(label: string): Button {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label)!;
  }

  async function click(label: string) {
    button(label).onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  it('should offer nobody first, then the current user and the other members', () => {
    const select = fixture.debugElement
      .queryAll(By.directive(Select))
      .map((debug) => debug.componentInstance as Select)
      .find(({ inputId }) => inputId === 'assignee')!;

    expect(projectMemberService.getMembers).toHaveBeenCalledWith(project.id);
    expect(select.options?.map(({ value }) => value)).toEqual([null, mario.userId, anna.userId]);
  });

  it('should create an unassigned task with medium priority in the project and close with it', async () => {
    await typeIn('name', ' Cookie banner ');

    await click(CREATE);

    expect(taskService.createTask).toHaveBeenCalledWith(project.id, {
      name: 'Cookie banner',
      description: undefined,
      priority: TaskPriority.Medium,
      assigneeId: undefined,
    });
    expect(closedWith).toEqual([task]);
  });

  it('should create the task with the chosen priority, description and assignee', async () => {
    await typeIn('name', 'Cookie banner');
    await typeIn('description', ' Show it once ');
    await typeIn('priority', TaskPriority.Highest);
    await typeIn('assigneeId', anna.userId);

    await click(CREATE);

    expect(taskService.createTask).toHaveBeenCalledWith(project.id, {
      name: 'Cookie banner',
      description: 'Show it once',
      priority: TaskPriority.Highest,
      assigneeId: anna.userId,
    });
  });

  it('should not create the task and show the errors when the name is blank', async () => {
    await typeIn('name', '   ');

    await click(CREATE);

    expect(taskService.createTask).not.toHaveBeenCalled();
    expect(form().get('name')!.touched).toBe(true);
  });

  it('should stay open and allow to create again when the task cannot be created', async () => {
    taskService.createTask.mockReturnValue(throwError(() => new Error('not found')));
    await typeIn('name', 'Cookie banner');

    await click(CREATE);

    expect(closedWith).toEqual([]);
    expect(button(CREATE).loading).toBe(false);
  });

  it('should close without asking even when something was typed', async () => {
    await typeIn('name', 'Cookie');

    await click(CANCEL);

    expect(closedWith).toEqual([undefined]);
  });
});
