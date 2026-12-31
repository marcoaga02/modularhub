import { CdkDragDrop, CdkDropList } from '@angular/cdk/drag-drop';
import { signal, Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, convertToParamMap, Params, provideRouter, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { SelectButton } from 'primeng/selectbutton';
import { Table } from 'primeng/table';
import { BehaviorSubject, EMPTY, map, Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { NotificationService } from 'app/core/utils/services/notification.service';
import {
  ProjectMemberResponse,
  ProjectPermission,
  ProjectResponse,
  TaskListResponse,
  TaskPriority,
  TaskResponse,
  TaskStateResponse,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { NO_TASK_CRITERIA, TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskAssigneeSelectComponent } from 'app/modules/taskdule/pages/task-assignee-select/task-assignee-select.component';
import { TaskBoardComponent } from 'app/modules/taskdule/pages/task-board/task-board.component';
import { TaskFiltersComponent } from 'app/modules/taskdule/pages/task-filters/task-filters.component';
import {
  TaskFormComponent,
  TaskFormConfig,
} from 'app/modules/taskdule/pages/task-form/task-form.component';
import { TaskListComponent } from 'app/modules/taskdule/pages/task-list/task-list.component';
import { TaskPrioritySelectComponent } from 'app/modules/taskdule/pages/task-priority-select/task-priority-select.component';
import { TaskStateSelectComponent } from 'app/modules/taskdule/pages/task-state-select/task-state-select.component';
import {
  ADMIN_ROLE,
  MEMBER_PERMISSIONS,
  MEMBER_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('TaskListComponent', () => {
  const DEBOUNCE_MS = 200;
  const NEW_TASK = 'modules.taskdule.pages.task-list.new-task';

  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'Website',
    code: 'WEB',
    role: MEMBER_ROLE,
    permissions: MEMBER_PERMISSIONS,
  };
  const banner = taskWith('banner-id', 'WEB-1', 'Cookie banner');
  const footer = taskWith('footer-id', 'WEB-2', 'Footer links');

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
  const states: WorkflowStateResponse[] = [
    {
      id: 'todo-id' as UUID,
      name: 'To Do',
      initialState: true,
      finalState: false,
      taskCount: 2,
    },
  ];
  const loginCriteria: TaskCriteria = { ...NO_TASK_CRITERIA, text: 'login' };
  const footerCriteria: TaskCriteria = { ...NO_TASK_CRITERIA, text: 'footer' };

  function listOf(tasks: TaskResponse[], total = 2): TaskListResponse {
    return { total, tasks };
  }

  function taskWith(id: string, key: string, name: string): TaskResponse {
    return {
      id: id as UUID,
      key,
      name,
      priority: TaskPriority.Medium,
      state: { id: 'todo-id' as UUID, name: 'To Do' },
    };
  }

  let fixture: ComponentFixture<TaskListComponent>;
  let taskService: {
    getTasks: Mock<(projectId: UUID, criteria: TaskCriteria) => Observable<TaskListResponse>>;
    updatePriority: Mock;
    updateAssignee: Mock;
    updateState: Mock;
    updatePosition: Mock;
  };
  let dialogService: {
    open: Mock<
      (
        component: unknown,
        config: { data: TaskFormConfig },
      ) => { onClose: Observable<TaskResponse | undefined> }
    >;
  };
  let formDialogClose: Subject<TaskResponse | undefined>;
  let permissions: ProjectPermission[];
  let queryParams: BehaviorSubject<Params>;
  let notifications: { success: Mock };
  let workflowService: { getWorkflow: Mock };
  let projectMemberService: { getMembers: Mock };

  beforeEach(() => {
    notifications = { success: vi.fn() };
    workflowService = { getWorkflow: vi.fn().mockReturnValue(of({ states, transitions: [] })) };
    projectMemberService = { getMembers: vi.fn().mockReturnValue(of([anna, mario])) };
    permissions = MEMBER_PERMISSIONS;
    queryParams = new BehaviorSubject<Params>({});
    taskService = {
      getTasks: vi.fn().mockReturnValue(of(listOf([banner, footer]))),
      updatePriority: vi.fn().mockReturnValue(of(undefined)),
      updateAssignee: vi.fn().mockReturnValue(of(undefined)),
      updateState: vi.fn().mockReturnValue(of(undefined)),
      updatePosition: vi.fn().mockReturnValue(of(undefined)),
    };
    dialogService = {
      open: vi.fn(() => {
        formDialogClose = new Subject();
        return { onClose: formDialogClose.asObservable() };
      }),
    };
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  async function createComponent() {
    await TestBed.configureTestingModule({
      imports: [TaskListComponent],
      providers: [
        provideTranslateService({ lang: 'en' }),
        provideRouter([]),
        { provide: NotificationService, useValue: notifications },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { data: { project: { ...project, permissions } } },
            queryParamMap: queryParams.pipe(map(convertToParamMap)),
          },
        },
        { provide: TaskService, useValue: taskService },
        { provide: WorkflowService, useValue: workflowService },
        { provide: ProjectMemberService, useValue: projectMemberService },
        { provide: AccountService, useValue: { account: signal({ username: 'mario' }) } },
        { provide: DialogService, useValue: dialogService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TaskListComponent);
  }

  async function setUp() {
    await createComponent();
    await fixture.whenStable();
  }

  function loadError(): LoadErrorComponent | undefined {
    return fixture.debugElement.query(By.directive(LoadErrorComponent))?.componentInstance;
  }

  async function retry() {
    loadError()!.retry.emit();
    await fixture.whenStable();
  }

  function shownTasks(): TaskResponse[] | undefined {
    return fixture.debugElement.query(By.directive(Table))?.componentInstance.value;
  }

  function filters(): TaskFiltersComponent | undefined {
    return fixture.debugElement.query(By.directive(TaskFiltersComponent))?.componentInstance;
  }

  function filterBy(criteria: TaskCriteria) {
    filters()!.criteria.set(criteria);
    vi.advanceTimersByTime(DEBOUNCE_MS);
    fixture.detectChanges();
  }

  function button(label: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label);
  }

  describe('loading', () => {
    it('should load and show the tasks of the project', async () => {
      await setUp();

      expect(taskService.getTasks).toHaveBeenCalledWith(project.id, NO_TASK_CRITERIA);
      expect(shownTasks()).toEqual([banner, footer]);
      expect(filters()!.states()).toEqual(states);
    });

    it('should offer the members in the filters, the current user first', async () => {
      await setUp();

      expect(filters()!.people()).toEqual([mario, anna]);
    });

    it('should load everything again on retry when the tasks cannot be loaded', async () => {
      taskService.getTasks.mockReturnValueOnce(throwError(() => new Error('unavailable')));
      workflowService.getWorkflow.mockReturnValueOnce(EMPTY);
      projectMemberService.getMembers.mockReturnValueOnce(EMPTY);
      await setUp();
      expect(shownTasks()).toBeUndefined();

      await retry();

      expect(loadError()).toBeUndefined();
      expect(shownTasks()).toEqual([banner, footer]);
      expect(filters()!.states()).toEqual(states);
      expect(filters()!.people()).toEqual([mario, anna]);
    });
  });

  describe('filters', () => {
    beforeEach(async () => {
      vi.useFakeTimers();
      await createComponent();
      fixture.detectChanges();
    });

    it('should load the tasks that match the criteria', () => {
      taskService.getTasks.mockReturnValue(of(listOf([banner])));

      filterBy(loginCriteria);

      expect(taskService.getTasks).toHaveBeenLastCalledWith(project.id, loginCriteria);
      expect(shownTasks()).toEqual([banner]);
    });

    it('should load the tasks once when the criteria change quickly', () => {
      taskService.getTasks.mockClear();

      filters()!.criteria.set(loginCriteria);
      filterBy(footerCriteria);

      expect(taskService.getTasks).toHaveBeenCalledExactlyOnceWith(project.id, footerCriteria);
    });

    it('should ignore the response of the previous criteria when it arrives late', () => {
      const loginTasks = new Subject<TaskListResponse>();
      taskService.getTasks
        .mockReturnValueOnce(loginTasks)
        .mockReturnValueOnce(of(listOf([footer])));

      filterBy(loginCriteria);
      filterBy(footerCriteria);
      loginTasks.next(listOf([banner]));
      loginTasks.complete();
      fixture.detectChanges();

      expect(shownTasks()).toEqual([footer]);
    });

    it('should keep the filters working after a failed load', () => {
      taskService.getTasks.mockReturnValue(throwError(() => new Error('unavailable')));
      filterBy(loginCriteria);

      taskService.getTasks.mockReturnValue(of(listOf([footer])));
      filterBy(footerCriteria);

      expect(shownTasks()).toEqual([footer]);
    });

    it('should keep the tasks already shown when the filtered ones cannot be loaded', () => {
      taskService.getTasks.mockReturnValue(throwError(() => new Error('unavailable')));

      filterBy(loginCriteria);

      expect(loadError()).toBeUndefined();
      expect(shownTasks()).toEqual([banner, footer]);
    });

    it('should clear the filters from the empty state when no task matches', () => {
      taskService.getTasks.mockReturnValue(of(listOf([])));
      filterBy(loginCriteria);
      taskService.getTasks.mockReturnValue(of(listOf([banner, footer])));

      fixture.debugElement
        .query(By.directive(EmptyStateComponent))
        .componentInstance.clearFilters.emit();
      vi.advanceTimersByTime(DEBOUNCE_MS);
      fixture.detectChanges();

      expect(taskService.getTasks).toHaveBeenLastCalledWith(project.id, NO_TASK_CRITERIA);
      expect(shownTasks()).toEqual([banner, footer]);
    });

    it('should keep the filters when a task is created', () => {
      filterBy(loginCriteria);
      button(NEW_TASK)!.onClick.emit(new MouseEvent('click'));

      formDialogClose.next(banner);

      expect(taskService.getTasks).toHaveBeenLastCalledWith(project.id, loginCriteria);
    });
  });

  describe('inline changes', () => {
    const done: TaskStateResponse = { id: 'done-id' as UUID, name: 'Done' };

    beforeEach(() => setUp());

    function firstRow<T>(component: Type<T>): T {
      return fixture.debugElement.query(By.directive(component)).componentInstance;
    }

    it('should save the changed properties and show them in the row', () => {
      firstRow(TaskPrioritySelectComponent).priorityChange.emit(TaskPriority.High);
      firstRow(TaskAssigneeSelectComponent).assigneeChange.emit(mario);
      firstRow(TaskStateSelectComponent).stateChange.emit(done);
      fixture.detectChanges();

      expect(taskService.updatePriority).toHaveBeenCalledExactlyOnceWith(
        project.id,
        banner.id,
        TaskPriority.High,
      );
      expect(taskService.updateAssignee).toHaveBeenCalledExactlyOnceWith(
        project.id,
        banner.id,
        mario.userId,
      );
      expect(taskService.updateState).toHaveBeenCalledExactlyOnceWith(
        project.id,
        banner.id,
        done.id,
      );
      expect(shownTasks()).toEqual([
        { ...banner, priority: TaskPriority.High, assignee: mario, state: done },
        footer,
      ]);
    });

    it('should remove the assignee when nobody is chosen', () => {
      firstRow(TaskAssigneeSelectComponent).assigneeChange.emit(undefined);

      expect(taskService.updateAssignee).toHaveBeenCalledExactlyOnceWith(
        project.id,
        banner.id,
        undefined,
      );
    });

    it('should show the saved tasks again when a change is rejected', () => {
      taskService.updateState.mockReturnValue(throwError(() => new Error('conflict')));

      firstRow(TaskStateSelectComponent).stateChange.emit(done);
      fixture.detectChanges();

      expect(taskService.getTasks).toHaveBeenCalledTimes(2);
      expect(shownTasks()).toEqual([banner, footer]);
    });
  });

  describe('reordering', () => {
    const newsletter = taskWith('newsletter-id', 'WEB-3', 'Newsletter');

    beforeEach(async () => {
      taskService.getTasks.mockReturnValue(of(listOf([banner, footer, newsletter], 3)));
      await setUp();
    });

    function drop(previousIndex: number, currentIndex: number) {
      fixture.debugElement
        .query(By.directive(CdkDropList))
        .injector.get(CdkDropList)
        .dropped.emit({ previousIndex, currentIndex } as CdkDragDrop<unknown>);
      fixture.detectChanges();
    }

    it('should move the task after the one that precedes it', () => {
      drop(0, 1);

      expect(shownTasks()).toEqual([footer, banner, newsletter]);
      expect(taskService.updatePosition).toHaveBeenCalledExactlyOnceWith(
        project.id,
        banner.id,
        footer.id,
      );
    });

    it('should move the task to the top when nothing precedes it', () => {
      drop(2, 0);

      expect(shownTasks()).toEqual([newsletter, banner, footer]);
      expect(taskService.updatePosition).toHaveBeenCalledExactlyOnceWith(
        project.id,
        newsletter.id,
        undefined,
      );
    });

    it('should save nothing when the task is dropped where it was', () => {
      drop(1, 1);

      expect(taskService.updatePosition).not.toHaveBeenCalled();
    });

    it('should show the saved order again when the move is rejected', () => {
      taskService.updatePosition.mockReturnValue(throwError(() => new Error('not found')));

      drop(0, 1);

      expect(taskService.getTasks).toHaveBeenCalledTimes(2);
      expect(shownTasks()).toEqual([banner, footer, newsletter]);
    });
  });

  describe('board', () => {
    const done: TaskStateResponse = { id: 'done-id' as UUID, name: 'Done' };

    function board(): TaskBoardComponent | undefined {
      return fixture.debugElement.query(By.directive(TaskBoardComponent))?.componentInstance;
    }

    it('should open on the list', async () => {
      await setUp();

      expect(board()).toBeUndefined();
      expect(shownTasks()).toEqual([banner, footer]);
    });

    it('should show the view of the url without loading the tasks again', async () => {
      await setUp();

      queryParams.next({ view: 'board' });
      fixture.detectChanges();

      expect(board()!.tasks()).toEqual([banner, footer]);
      expect(shownTasks()).toBeUndefined();
      expect(taskService.getTasks).toHaveBeenCalledTimes(1);
    });

    it.each([
      ['board', 'board'],
      ['list', null],
    ])('should put the chosen view in the url: %s', async (view, param) => {
      await setUp();
      const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

      fixture.debugElement
        .query(By.directive(SelectButton))
        .triggerEventHandler('ngModelChange', view);

      expect(navigate).toHaveBeenCalledExactlyOnceWith([], {
        relativeTo: TestBed.inject(ActivatedRoute),
        queryParams: { view: param },
      });
    });

    it('should save the state of a moved task', async () => {
      queryParams.next({ view: 'board' });
      await setUp();

      board()!.stateChange.emit({ taskId: banner.id, state: done });
      fixture.detectChanges();

      expect(taskService.updateState).toHaveBeenCalledExactlyOnceWith(
        project.id,
        banner.id,
        done.id,
      );
      expect(board()!.tasks()).toEqual([{ ...banner, state: done }, footer]);
    });
  });

  describe('empty project', () => {
    it('should not show the filters when the project has no tasks', async () => {
      taskService.getTasks.mockReturnValue(of(listOf([], 0)));

      await setUp();

      expect(filters()).toBeUndefined();
      expect(shownTasks()).toBeUndefined();
    });
  });

  describe('permissions', () => {
    it('should not allow to create tasks without the create permission', async () => {
      permissions = [ProjectPermission.TaskUpdate];

      await setUp();

      expect(button(NEW_TASK)).toBeUndefined();
    });

    it('should not allow to change or reorder the tasks without the update permission', async () => {
      permissions = [ProjectPermission.TaskCreate];

      await setUp();

      const { debugElement } = fixture;
      const inlineChanges = [
        TaskPrioritySelectComponent,
        TaskAssigneeSelectComponent,
        TaskStateSelectComponent,
      ].map((select) => debugElement.query(By.directive(select)).componentInstance.readOnly());
      expect(inlineChanges).toEqual([true, true, true]);
      expect(debugElement.query(By.directive(CdkDropList)).injector.get(CdkDropList).disabled).toBe(
        true,
      );
    });

    it('should not allow to move the tasks of the board without the update permission', async () => {
      permissions = [ProjectPermission.TaskCreate];
      queryParams.next({ view: 'board' });

      await setUp();

      const board: TaskBoardComponent = fixture.debugElement.query(
        By.directive(TaskBoardComponent),
      ).componentInstance;
      expect(board.readOnly()).toBe(true);
    });
  });

  describe('add', () => {
    it('should open the task form of the project', async () => {
      await setUp();

      button(NEW_TASK)!.onClick.emit(new MouseEvent('click'));

      expect(dialogService.open.mock.lastCall![0]).toBe(TaskFormComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({ project });
    });

    it('should show a message and reload the tasks when a task is created', async () => {
      await setUp();
      button(NEW_TASK)!.onClick.emit(new MouseEvent('click'));
      const created = taskWith('newsletter-id', 'WEB-3', 'Newsletter');
      taskService.getTasks.mockReturnValue(of(listOf([banner, footer, created], 3)));

      formDialogClose.next(created);
      await fixture.whenStable();

      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.task-list.creation-message',
      );
      expect(shownTasks()).toEqual([banner, footer, created]);
    });

    it('should do nothing when the task form is closed without result', async () => {
      await setUp();
      button(NEW_TASK)!.onClick.emit(new MouseEvent('click'));

      formDialogClose.next(undefined);
      await fixture.whenStable();

      expect(notifications.success).not.toHaveBeenCalled();
      expect(taskService.getTasks).toHaveBeenCalledTimes(1);
    });
  });
});
