import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Checkbox } from 'primeng/checkbox';
import { InputText } from 'primeng/inputtext';
import { Popover } from 'primeng/popover';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import {
  ProjectMemberResponse,
  TaskPriority,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskFiltersComponent } from 'app/modules/taskdule/pages/task-filters/task-filters.component';
import { ADMIN_ROLE, MEMBER_ROLE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('TaskFiltersComponent', () => {
  const todo: WorkflowStateResponse = {
    id: 'todo-id' as UUID,
    name: 'To Do',
    initialState: true,
    finalState: false,
    taskCount: 1,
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
  const filtered: TaskCriteria = {
    stateIds: [todo.id],
    priorities: [TaskPriority.High],
    text: 'login',
    assigneeIds: [mario.userId],
    unassigned: false,
  };

  let fixture: ComponentFixture<TaskFiltersComponent>;

  async function setUp(criteria: TaskCriteria) {
    await TestBed.configureTestingModule({
      imports: [TaskFiltersComponent],
      providers: [
        provideTranslateService({ lang: 'en' }),
        { provide: AccountService, useValue: { account: signal({ username: 'mario' }) } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TaskFiltersComponent);
    fixture.componentRef.setInput('states', [todo]);
    fixture.componentRef.setInput('people', [mario, anna]);
    fixture.componentRef.setInput('criteria', criteria);
    await fixture.whenStable();
  }

  async function openPanel() {
    const popover = fixture.debugElement.query(By.directive(Popover)).componentInstance as Popover;
    popover.show(new MouseEvent('click'), document.body);
    await fixture.whenStable();
  }

  function changeCheckbox(value: unknown, selection: unknown[]) {
    fixture.debugElement
      .queryAll(By.directive(Checkbox))
      .find((debug) => (debug.componentInstance as Checkbox).value === value)!
      .injector.get(NgModel)
      .viewToModelUpdate(selection);
  }

  it('should change only the text when searching', async () => {
    await setUp(filtered);

    fixture.debugElement
      .query(By.directive(InputText))
      .injector.get(NgModel)
      .viewToModelUpdate('WEB-1');

    expect(fixture.componentInstance.criteria()).toEqual({ ...filtered, text: 'WEB-1' });
  });

  it('should change only the priorities when a priority is selected', async () => {
    await setUp(filtered);
    await openPanel();

    changeCheckbox(TaskPriority.Low, [TaskPriority.High, TaskPriority.Low]);

    expect(fixture.componentInstance.criteria()).toEqual({
      ...filtered,
      priorities: [TaskPriority.High, TaskPriority.Low],
    });
  });

  it('should change only the states when a state is selected', async () => {
    await setUp({ ...filtered, stateIds: [] });
    await openPanel();

    changeCheckbox(todo.id, [todo.id]);

    expect(fixture.componentInstance.criteria()).toEqual(filtered);
  });

  it('should change only the assignees when a person is selected', async () => {
    await setUp(filtered);
    await openPanel();

    changeCheckbox(anna.userId, [mario.userId, anna.userId]);

    expect(fixture.componentInstance.criteria()).toEqual({
      ...filtered,
      assigneeIds: [mario.userId, anna.userId],
    });
  });

  it('should keep the selected people when the tasks without assignee are included', async () => {
    await setUp(filtered);
    await openPanel();

    fixture.debugElement
      .queryAll(By.directive(Checkbox))
      .find((debug) => (debug.componentInstance as Checkbox).binary)!
      .injector.get(NgModel)
      .viewToModelUpdate(true);

    expect(fixture.componentInstance.criteria()).toEqual({ ...filtered, unassigned: true });
  });
});
