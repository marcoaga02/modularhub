import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { MessageService, ToastMessageOptions } from 'primeng/api';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Skeleton } from 'primeng/skeleton';
import { Table } from 'primeng/table';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { ProjectResponse, TaskPriority, TaskResponse } from 'app/modules/taskdule/api/generated';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import {
  TaskFormComponent,
  TaskFormConfig,
} from 'app/modules/taskdule/pages/task-form/task-form.component';
import { TaskListComponent } from 'app/modules/taskdule/pages/task-list/task-list.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

describe('TaskListComponent', () => {
  const NEW_TASK = 'modules.taskdule.pages.task-list.new-task';

  const project: ProjectResponse = { id: 'project-id' as UUID, name: 'Website', code: 'WEB' };
  const banner = taskWith('banner-id', 'WEB-1', 'Cookie banner');
  const footer = taskWith('footer-id', 'WEB-2', 'Footer links');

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
  let taskService: { getTasks: Mock<(projectId: UUID) => Observable<TaskResponse[]>> };
  let granted: string[];
  let dialogService: {
    open: Mock<
      (
        component: unknown,
        config: { data: TaskFormConfig },
      ) => { onClose: Observable<TaskResponse | undefined> }
    >;
  };
  let formDialogClose: Subject<TaskResponse | undefined>;
  let messages: ToastMessageOptions[];

  beforeEach(() => {
    taskService = { getTasks: vi.fn().mockReturnValue(of([banner, footer])) };
    granted = Object.values(TaskdulePermissions);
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
        MessageService,
        { provide: ActivatedRoute, useValue: { snapshot: { data: { project } } } },
        { provide: TaskService, useValue: taskService },
        {
          provide: AccountService,
          useValue: { hasPermission: (permission: string) => granted.includes(permission) },
        },
        { provide: DialogService, useValue: dialogService },
      ],
    }).compileComponents();

    messages = [];
    TestBed.inject(MessageService).messageObserver.subscribe((m) =>
      messages.push(...(Array.isArray(m) ? m : [m])),
    );

    fixture = TestBed.createComponent(TaskListComponent);
  }

  async function setUp() {
    await createComponent();
    await fixture.whenStable();
  }

  function shownTasks(): TaskResponse[] | undefined {
    return fixture.debugElement.query(By.directive(Table))?.componentInstance.value;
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

      expect(taskService.getTasks).toHaveBeenCalledWith(project.id);
      expect(shownTasks()).toEqual([banner, footer]);
    });

    it('should stop loading when the tasks cannot be loaded', async () => {
      taskService.getTasks.mockReturnValue(throwError(() => new Error('unavailable')));
      vi.useFakeTimers();
      await createComponent();

      fixture.detectChanges();
      vi.advanceTimersByTime(MAX_RETRY_ATTEMPTS * RETRY_DELAY_MS);
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.directive(Skeleton))).toBeNull();
      expect(shownTasks()).toBeUndefined();
    });
  });

  describe('add', () => {
    it('should not show the new task button without the create permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];

      await setUp();

      expect(button(NEW_TASK)).toBeUndefined();
    });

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
      taskService.getTasks.mockReturnValue(of([banner, footer, created]));

      formDialogClose.next(created);
      await fixture.whenStable();

      expect(messages).toEqual([
        { severity: 'success', detail: 'modules.taskdule.pages.task-list.creation-message' },
      ]);
      expect(shownTasks()).toEqual([banner, footer, created]);
    });

    it('should do nothing when the task form is closed without result', async () => {
      await setUp();
      button(NEW_TASK)!.onClick.emit(new MouseEvent('click'));

      formDialogClose.next(undefined);
      await fixture.whenStable();

      expect(messages).toEqual([]);
      expect(taskService.getTasks).toHaveBeenCalledTimes(1);
    });
  });
});
