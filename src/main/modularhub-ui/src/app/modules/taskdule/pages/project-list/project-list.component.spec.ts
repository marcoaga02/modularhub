import { HttpHeaders, HttpResponse } from '@angular/common/http';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideRouter, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { MessageService, ToastMessageOptions } from 'primeng/api';
import { MenuItem } from 'primeng/api';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Menu } from 'primeng/menu';
import { Paginator } from 'primeng/paginator';
import { ProgressSpinner } from 'primeng/progressspinner';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { HttpHeader } from 'app/core/api/http-header';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectCriteria } from 'app/modules/taskdule/api/project-criteria';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { ProjectCardComponent } from 'app/modules/taskdule/pages/project-card/project-card.component';
import {
  ProjectDeleteComponent,
  ProjectDeleteConfig,
} from 'app/modules/taskdule/pages/project-delete/project-delete.component';
import {
  ProjectFormComponent,
  ProjectFormConfig,
} from 'app/modules/taskdule/pages/project-form/project-form.component';
import { ProjectListComponent } from 'app/modules/taskdule/pages/project-list/project-list.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

@Component({ template: '' })
class WorkflowPageStub {}

describe('ProjectListComponent', () => {
  const DEFAULT_WORKFLOW = 'modules.taskdule.pages.project-list.default-workflow';
  const NEW_PROJECT = 'modules.taskdule.pages.project-list.new-project';
  const EDIT = 'general.button.label.edit';
  const DELETE = 'general.button.label.delete';
  const WORKFLOW = 'modules.taskdule.pages.project-card.workflow';
  const FILTER_DEBOUNCE_MS = 200;
  const PAGE_SIZE = 12;

  const modularHub = projectWith('mh-id', 'ModularHub', 'MH');
  const homelab = projectWith('hl-id', 'Homelab', 'HL');

  function projectWith(id: string, name: string, code: string): ProjectResponse {
    return { id: id as UUID, name, code };
  }

  function page(projects: ProjectResponse[] | null, total = projects?.length ?? 0) {
    return of(
      new HttpResponse({
        body: projects,
        headers: new HttpHeaders({ [HttpHeader.TotalCount]: String(total) }),
      }),
    );
  }

  let fixture: ComponentFixture<ProjectListComponent>;
  let projectService: {
    getProjects: Mock<
      (criteria: ProjectCriteria) => Observable<HttpResponse<ProjectResponse[] | null>>
    >;
  };
  let granted: string[];
  let dialogService: {
    open: Mock<
      (
        component: unknown,
        config: { data: ProjectFormConfig | ProjectDeleteConfig },
      ) => { onClose: Observable<ProjectResponse | undefined> }
    >;
  };
  let formDialogClose: Subject<ProjectResponse | undefined>;
  let messages: ToastMessageOptions[];

  beforeEach(() => {
    projectService = { getProjects: vi.fn().mockReturnValue(page([modularHub, homelab])) };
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
      imports: [ProjectListComponent],
      providers: [
        provideTranslateService({ lang: 'en' }),
        provideRouter([{ path: 'taskdule/projects/:uuid/workflow', component: WorkflowPageStub }]),
        MessageService,
        { provide: ProjectService, useValue: projectService },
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

    fixture = TestBed.createComponent(ProjectListComponent);
  }

  async function setUp() {
    await createComponent();
    await fixture.whenStable();
  }

  function shownProjects(): ProjectResponse[] {
    return fixture.debugElement
      .queryAll(By.directive(ProjectCardComponent))
      .map((debug) => (debug.componentInstance as ProjectCardComponent).project());
  }

  function paginator(): Paginator {
    return fixture.debugElement.query(By.directive(Paginator)).componentInstance;
  }

  function button(label: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((b) => b.label === label);
  }

  function menuItem(label: string): MenuItem | undefined {
    const menu: Menu | undefined = fixture.debugElement.query(
      By.directive(Menu),
    )?.componentInstance;
    return menu?.model?.find((item) => item.label === label);
  }

  function type(text: string) {
    fixture.debugElement.query(By.directive(NgModel)).injector.get(NgModel).viewToModelUpdate(text);
  }

  function lastCriteria(): ProjectCriteria {
    return projectService.getProjects.mock.lastCall![0];
  }

  describe('loading', () => {
    it('should load the first page and show the projects with their total', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));

      await setUp();

      expect(lastCriteria().page).toBe(0);
      expect(lastCriteria().size).toBe(PAGE_SIZE);
      expect(shownProjects()).toEqual([modularHub, homelab]);
      expect(paginator().totalRecords).toBe(42);
    });

    it('should load the page requested by the paginator', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();

      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();

      expect(lastCriteria().page).toBe(2);
      expect(paginator().first).toBe(24);
    });

    it('should stop loading when the projects cannot be loaded', async () => {
      projectService.getProjects.mockReturnValue(throwError(() => new Error('unavailable')));
      vi.useFakeTimers();
      await createComponent();

      fixture.detectChanges();
      vi.advanceTimersByTime(MAX_RETRY_ATTEMPTS * RETRY_DELAY_MS);
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.directive(ProgressSpinner))).toBeNull();
      expect(shownProjects()).toEqual([]);
    });
  });

  describe('filter', () => {
    it('should reload the first page filtered by the typed text after a pause', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      vi.useFakeTimers();

      type('mod');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS - 1);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore);
      vi.advanceTimersByTime(1);

      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().filter.text).toBe('mod');
      expect(lastCriteria().offset).toBe(0);
    });

    it('should clear the filter and go back to the first page', async () => {
      await setUp();
      projectService.getProjects.mockReturnValue(page([]));
      vi.useFakeTimers();
      type('zzz');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS);
      fixture.detectChanges();
      projectService.getProjects.mockReturnValue(page([modularHub, homelab]));

      fixture.debugElement
        .query(By.directive(EmptyStateComponent))
        .componentInstance.clearFilters.emit();
      fixture.detectChanges();

      expect(lastCriteria().filter.text).toBe('');
      expect(lastCriteria().offset).toBe(0);
      expect(shownProjects()).toEqual([modularHub, homelab]);
    });
  });

  describe('add', () => {
    it('should not show the new project button without the create permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];

      await setUp();

      expect(button(NEW_PROJECT)).toBeUndefined();
    });

    it('should open the project form', async () => {
      await setUp();

      button(NEW_PROJECT)!.onClick.emit(new MouseEvent('click'));

      expect(dialogService.open.mock.lastCall![0]).toBe(ProjectFormComponent);
    });

    it('should show a message and reload the first page when a project is created', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      button(NEW_PROJECT)!.onClick.emit(new MouseEvent('click'));

      formDialogClose.next(modularHub);
      await fixture.whenStable();

      expect(messages).toEqual([
        { severity: 'success', detail: 'modules.taskdule.pages.project-list.creation-message' },
      ]);
      expect(lastCriteria().offset).toBe(0);
      expect(paginator().first).toBe(0);
    });

    it('should do nothing when the project form is closed without result', async () => {
      await setUp();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      button(NEW_PROJECT)!.onClick.emit(new MouseEvent('click'));

      formDialogClose.next(undefined);
      await fixture.whenStable();

      expect(messages).toEqual([]);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore);
    });
  });

  describe('default workflow', () => {
    it('should allow to open the default workflow with its permission', async () => {
      await setUp();

      expect(button(DEFAULT_WORKFLOW)).toBeDefined();
    });

    it('should not allow to open the default workflow without its permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ, TaskdulePermissions.PROJECT_WORKFLOW_MANAGE];

      await setUp();

      expect(button(DEFAULT_WORKFLOW)).toBeUndefined();
    });
  });

  describe('workflow', () => {
    it('should open the workflow of the project of the card, even with only the read permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];
      await setUp();

      menuItem(WORKFLOW)!.command!({});
      await fixture.whenStable();

      expect(TestBed.inject(Router).url).toBe(`/taskdule/projects/${modularHub.id}/workflow`);
    });
  });

  describe('edit', () => {
    it('should not allow to edit without the update permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];

      await setUp();

      expect(menuItem(EDIT)).toBeUndefined();
    });

    it('should open the project form with the project of the card', async () => {
      await setUp();

      menuItem(EDIT)!.command!({});

      expect(dialogService.open.mock.lastCall![0]).toBe(ProjectFormComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({ project: modularHub });
    });

    it('should show a message and reload the current page when a project is updated', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      menuItem(EDIT)!.command!({});

      formDialogClose.next(modularHub);
      await fixture.whenStable();

      expect(messages).toEqual([
        { severity: 'success', detail: 'modules.taskdule.pages.project-list.edit-message' },
      ]);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().offset).toBe(24);
    });
  });

  describe('delete', () => {
    it('should not allow to delete without the delete permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ, TaskdulePermissions.PROJECT_UPDATE];

      await setUp();

      expect(menuItem(DELETE)).toBeUndefined();
    });

    it('should open the delete dialog with the project of the card', async () => {
      await setUp();

      menuItem(DELETE)!.command!({});

      expect(dialogService.open.mock.lastCall![0]).toBe(ProjectDeleteComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({ project: modularHub });
    });

    it('should show a message and reload the current page when a project is deleted', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      menuItem(DELETE)!.command!({});

      formDialogClose.next(modularHub);
      await fixture.whenStable();

      expect(messages).toEqual([
        { severity: 'success', detail: 'modules.taskdule.pages.project-list.delete-message' },
      ]);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().offset).toBe(24);
    });

    it('should do nothing when the delete dialog is closed without deleting', async () => {
      await setUp();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      menuItem(DELETE)!.command!({});

      formDialogClose.next(undefined);
      await fixture.whenStable();

      expect(messages).toEqual([]);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore);
    });

    it('should go back to the previous page when the last project of a page is deleted', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 25));
      await setUp();
      projectService.getProjects.mockReturnValue(page([modularHub], 25));
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      menuItem(DELETE)!.command!({});
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 24));

      formDialogClose.next(modularHub);
      await fixture.whenStable();

      expect(lastCriteria().offset).toBe(12);
      expect(paginator().first).toBe(12);
    });
  });
});
