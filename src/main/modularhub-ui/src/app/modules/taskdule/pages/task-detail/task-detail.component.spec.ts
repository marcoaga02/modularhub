import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, provideRouter, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import {
  ProjectPermission,
  ProjectResponse,
  TaskDetailResponse,
  TaskPriority,
  TaskUserResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { TaskDetailComponent } from 'app/modules/taskdule/pages/task-detail/task-detail.component';
import { TaskPropertiesComponent } from 'app/modules/taskdule/pages/task-properties/task-properties.component';
import { TaskTextEditorComponent } from 'app/modules/taskdule/pages/task-text-editor/task-text-editor.component';
import {
  ADMIN_PERMISSIONS,
  MEMBER_PERMISSIONS,
  MEMBER_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('TaskDetailComponent', () => {
  const NAME = 0;
  const DESCRIPTION = 1;
  const DELETE = 'general.button.label.delete';
  const ADD_DESCRIPTION = 'modules.taskdule.pages.task-detail.add-description';

  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'Website',
    code: 'WEB',
    role: MEMBER_ROLE,
    permissions: MEMBER_PERMISSIONS,
  };
  const mario: TaskUserResponse = {
    userId: 'mario-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'mario',
  };
  const task: TaskDetailResponse = {
    id: 'task-id' as UUID,
    key: 'WEB-1',
    name: 'Cookie banner',
    description: 'Show it once',
    priority: TaskPriority.Medium,
    state: { id: 'todo-id' as UUID, name: 'To Do' },
    createdOn: '2026-12-12T10:24:00Z',
    createdBy: mario,
  };
  const done = { id: 'done-id' as UUID, name: 'Done' };
  const workflow: WorkflowResponse = { states: [], transitions: [] };
  const failure = throwError(() => new Error('conflict'));

  let fixture: ComponentFixture<TaskDetailComponent>;
  let permissions: ProjectPermission[];
  let navigate: Mock;
  let notifications: { success: Mock };
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let taskService: Record<
    | 'getTask'
    | 'updateName'
    | 'updateDescription'
    | 'updateState'
    | 'updatePriority'
    | 'updateAssignee'
    | 'deleteTask',
    Mock
  >;

  beforeEach(() => {
    notifications = { success: vi.fn() };
    permissions = ADMIN_PERMISSIONS;
    confirmDialog = mockConfirmDialog();
    taskService = {
      getTask: vi.fn().mockReturnValue(of(task)),
      updateName: vi.fn(),
      updateDescription: vi.fn(),
      updateState: vi.fn(),
      updatePriority: vi.fn(),
      updateAssignee: vi.fn(),
      deleteTask: vi.fn().mockReturnValue(of(null)),
    };
  });

  async function setUp() {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService({ lang: 'en' }),
        provideRouter([]),
        { provide: NotificationService, useValue: notifications },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { data: { project: { ...project, permissions }, task } } },
        },
        { provide: AccountService, useValue: { account: signal({ username: 'mario' }) } },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: TaskService, useValue: taskService },
        { provide: WorkflowService, useValue: { getWorkflow: () => of(workflow) } },
        { provide: ProjectMemberService, useValue: { getMembers: () => of([mario]) } },
      ],
    });
    navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(TaskDetailComponent);
    await fixture.whenStable();
  }

  async function open(field: number) {
    const triggers = fixture.debugElement.queryAll(By.directive(ClickToEditDirective));
    triggers[field].injector.get(ClickToEditDirective).appClickToEdit.emit();
    await fixture.whenStable();
  }

  function editor(): TaskTextEditorComponent | undefined {
    return fixture.debugElement.query(By.directive(TaskTextEditorComponent))?.componentInstance;
  }

  async function save(text: string) {
    editor()!.save.emit(text);
    await fixture.whenStable();
  }

  function markAsChanged() {
    vi.spyOn(editor()!, 'hasChanges').mockReturnValue(true);
  }

  function properties(): TaskPropertiesComponent {
    return fixture.debugElement.query(By.directive(TaskPropertiesComponent)).componentInstance;
  }

  function button(text: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find(({ label }) => label === text);
  }

  describe('texts', () => {
    it('should save the name and close the editor', async () => {
      const renamed = { ...task, name: 'Cookie policy' };
      taskService.updateName.mockReturnValue(of(renamed));
      await setUp();
      await open(NAME);

      await save('Cookie policy');

      expect(taskService.updateName).toHaveBeenCalledWith(project.id, task.id, 'Cookie policy');
      expect(properties().task()).toEqual(renamed);
      expect(editor()).toBeUndefined();
    });

    it('should save the description', async () => {
      taskService.updateDescription.mockReturnValue(of(task));
      await setUp();
      await open(DESCRIPTION);

      await save('Show it twice');

      expect(taskService.updateDescription).toHaveBeenCalledWith(
        project.id,
        task.id,
        'Show it twice',
      );
    });

    it('should add the description when missing', async () => {
      taskService.updateName.mockReturnValue(of({ ...task, description: undefined }));
      await setUp();
      await open(NAME);
      await save(task.name);

      button(ADD_DESCRIPTION)!.onClick.emit(new MouseEvent('click'));
      await fixture.whenStable();

      expect(editor()!.value()).toBe('');
    });

    it('should leave out an empty description', async () => {
      taskService.updateDescription.mockReturnValue(of({ ...task, description: undefined }));
      await setUp();
      await open(DESCRIPTION);

      await save('');

      expect(taskService.updateDescription).toHaveBeenCalledWith(project.id, task.id, undefined);
    });

    it('should keep the editor open when the text cannot be saved', async () => {
      taskService.updateName.mockReturnValue(failure);
      await setUp();
      await open(NAME);
      const opened = editor();

      await save('Cookie policy');

      expect(editor()).toBe(opened);
      expect(editor()!.saving()).toBe(false);
    });

    it('should close the editor on cancel', async () => {
      await setUp();
      await open(NAME);

      editor()!.cancelled.emit();
      await fixture.whenStable();

      expect(editor()).toBeUndefined();
    });

    it('should open the other text without asking when nothing changed', async () => {
      await setUp();
      await open(NAME);

      await open(0);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(editor()!.value()).toBe(task.description);
    });

    it('should open the other text only once the changes are discarded', async () => {
      await setUp();
      await open(NAME);
      markAsChanged();

      await open(0);
      expect(editor()!.value()).toBe(task.name);

      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();
      expect(editor()!.value()).toBe(task.description);
    });

    it('should not open the other text while saving', async () => {
      taskService.updateName.mockReturnValue(new Subject());
      await setUp();
      await open(NAME);
      await save('Cookie policy');

      await open(0);

      expect(editor()!.value()).toBe(task.name);
    });

    it('should have unsaved changes only while the open text is changed', async () => {
      await setUp();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await open(NAME);
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      markAsChanged();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });
  });

  describe('read only', () => {
    it('should not allow to change the task without the update permission', async () => {
      permissions = [ProjectPermission.TaskCreate];

      await setUp();

      expect(fixture.debugElement.query(By.directive(ClickToEditDirective))).toBeNull();
      expect(properties().readOnly()).toBe(true);
    });
  });

  describe('properties', () => {
    it('should save the state, the priority and the assignee as soon as they are chosen', async () => {
      taskService.updateState.mockReturnValue(of(task));
      taskService.updatePriority.mockReturnValue(of(task));
      taskService.updateAssignee.mockReturnValue(of(task));
      await setUp();

      properties().stateChange.emit(done);
      properties().priorityChange.emit(TaskPriority.High);
      properties().assigneeChange.emit(mario);
      properties().assigneeChange.emit(undefined);

      expect(taskService.updateState).toHaveBeenCalledWith(project.id, task.id, done.id);
      expect(taskService.updatePriority).toHaveBeenCalledWith(
        project.id,
        task.id,
        TaskPriority.High,
      );
      expect(taskService.updateAssignee.mock.calls).toEqual([
        [project.id, task.id, mario.userId],
        [project.id, task.id, undefined],
      ]);
    });

    it('should show the chosen value right away and the saved task afterwards', async () => {
      const response = new Subject<TaskDetailResponse>();
      const saved = { ...task, state: done, updatedOn: '2026-12-27T16:08:00Z' };
      taskService.updateState.mockReturnValue(response);
      await setUp();

      properties().stateChange.emit(done);
      await fixture.whenStable();
      expect(properties().task().state).toEqual(done);

      response.next(saved);
      await fixture.whenStable();
      expect(properties().task()).toEqual(saved);
    });

    it('should show the previous value when the change cannot be saved', async () => {
      taskService.updateState.mockReturnValue(failure);
      taskService.getTask.mockReturnValue(failure);
      await setUp();

      properties().stateChange.emit(done);
      await fixture.whenStable();

      expect(properties().task()).toEqual(task);
    });

    it('should reload the task when the change cannot be saved', async () => {
      const reloaded = { ...task, state: { id: 'doing-id' as UUID, name: 'Doing' } };
      taskService.updateState.mockReturnValue(failure);
      taskService.getTask.mockReturnValue(of(reloaded));
      await setUp();

      properties().stateChange.emit(done);
      await fixture.whenStable();

      expect(taskService.getTask).toHaveBeenCalledWith(project.id, task.id);
      expect(properties().task()).toEqual(reloaded);
    });
  });

  describe('deletion', () => {
    it('should delete the task only once confirmed and go back to the tasks', async () => {
      await setUp();

      button(DELETE)!.onClick.emit(new MouseEvent('click'));
      expect(taskService.deleteTask).not.toHaveBeenCalled();
      confirmDialog.confirm.mock.lastCall![2]();

      expect(taskService.deleteTask).toHaveBeenCalledWith(project.id, task.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.task-detail.deletion-message',
      );
      expect(navigate).toHaveBeenCalledWith(['/taskdule', 'projects', project.id, 'tasks'], {
        queryParamsHandling: 'preserve',
      });
    });

    it('should leave the deleted task without asking for the unsaved changes', async () => {
      await setUp();
      await open(NAME);
      markAsChanged();

      button(DELETE)!.onClick.emit(new MouseEvent('click'));
      confirmDialog.confirm.mock.lastCall![2]();

      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);
    });

    it('should stay on the task when it cannot be deleted', async () => {
      taskService.deleteTask.mockReturnValue(of());
      await setUp();

      button(DELETE)!.onClick.emit(new MouseEvent('click'));
      confirmDialog.confirm.mock.lastCall![2]();

      expect(navigate).not.toHaveBeenCalled();
    });

    it('should not offer the deletion without its permission, even to the author', async () => {
      permissions = MEMBER_PERMISSIONS;

      await setUp();

      expect(button(DELETE)).toBeUndefined();
    });
  });
});
