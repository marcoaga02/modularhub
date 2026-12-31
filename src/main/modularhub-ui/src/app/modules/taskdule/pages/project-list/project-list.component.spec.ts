import { HttpHeaders, HttpResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideRouter, Router, RouterLink } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { MenuItem } from 'primeng/api';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Menu } from 'primeng/menu';
import { Paginator } from 'primeng/paginator';
import { SelectButton } from 'primeng/selectbutton';
import { Skeleton } from 'primeng/skeleton';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { HttpHeader } from 'app/core/api/http-header';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { NotificationService } from 'app/core/utils/services/notification.service';
import {
  JoinableProjectResponse,
  ProjectPermission,
  ProjectResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectCriteria } from 'app/modules/taskdule/api/project-criteria';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { JoinableProjectCardComponent } from 'app/modules/taskdule/pages/joinable-project-card/joinable-project-card.component';
import { ProjectCardComponent } from 'app/modules/taskdule/pages/project-card/project-card.component';
import { ProjectListComponent } from 'app/modules/taskdule/pages/project-list/project-list.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
  MEMBER_PERMISSIONS,
  MEMBER_ROLE,
  SYSTEM_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectListComponent', () => {
  const NEW_PROJECT = 'modules.taskdule.pages.project-list.new-project';
  const EDIT = 'general.button.label.edit';
  const DELETE = 'general.button.label.delete';
  const FILTER_DEBOUNCE_MS = 200;
  const PAGE_SIZE = 12;

  const modularHub = projectWith('mh-id', 'ModularHub', 'MH');
  const homelab = projectWith('hl-id', 'Homelab', 'HL');
  const website: JoinableProjectResponse = { id: 'web-id' as UUID, name: 'Website', code: 'WEB' };

  function projectWith(
    id: string,
    name: string,
    code: string,
    role = ADMIN_ROLE,
    permissions = ADMIN_PERMISSIONS,
  ): ProjectResponse {
    return { id: id as UUID, name, code, role, permissions };
  }

  function page<T>(projects: T[] | null, total = projects?.length ?? 0) {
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
    getJoinableProjects: Mock<
      (criteria: ProjectCriteria) => Observable<HttpResponse<JoinableProjectResponse[] | null>>
    >;
  };
  let projectMemberService: { joinProject: Mock };
  let granted: string[];
  let confirmed: Subject<ProjectResponse>;
  let projectDialogs: { create: Mock; edit: Mock; delete: Mock };
  let notifications: { success: Mock };

  beforeEach(() => {
    projectService = {
      getProjects: vi.fn().mockReturnValue(page([modularHub, homelab])),
      getJoinableProjects: vi.fn().mockReturnValue(page([website])),
    };
    projectMemberService = { joinProject: vi.fn().mockReturnValue(of(null)) };
    granted = Object.values(TaskdulePermissions);
    confirmed = new Subject();
    notifications = { success: vi.fn() };
    projectDialogs = {
      create: vi.fn().mockReturnValue(confirmed),
      edit: vi.fn().mockReturnValue(confirmed),
      delete: vi.fn().mockReturnValue(confirmed),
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
        provideRouter([]),
        { provide: ProjectService, useValue: projectService },
        { provide: ProjectMemberService, useValue: projectMemberService },
        {
          provide: AccountService,
          useValue: { hasPermission: (permission: string) => granted.includes(permission) },
        },
        { provide: ProjectDialogsService, useValue: projectDialogs },
        { provide: NotificationService, useValue: notifications },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ProjectListComponent);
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
    fixture.debugElement
      .query(By.directive(InputText))
      .injector.get(NgModel)
      .viewToModelUpdate(text);
  }

  function lastCriteria(): ProjectCriteria {
    return projectService.getProjects.mock.lastCall![0];
  }

  function isSkeletonShown(): boolean {
    return fixture.debugElement.query(By.directive(Skeleton)) !== null;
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

    it('should show the skeleton only until the first projects arrive', async () => {
      const firstPage = new Subject<HttpResponse<ProjectResponse[] | null>>();
      projectService.getProjects.mockReturnValue(firstPage);
      await setUp();
      expect(isSkeletonShown()).toBe(true);
      firstPage.next(
        new HttpResponse({
          body: [modularHub, homelab],
          headers: new HttpHeaders({ [HttpHeader.TotalCount]: '42' }),
        }),
      );
      await fixture.whenStable();
      projectService.getProjects.mockReturnValue(new Subject());

      paginator().onPageChange.emit({ first: PAGE_SIZE, rows: PAGE_SIZE });
      await fixture.whenStable();

      expect(isSkeletonShown()).toBe(false);
      expect(shownProjects()).toEqual([modularHub, homelab]);
    });

    it('should load the page requested by the paginator', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();

      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();

      expect(lastCriteria().page).toBe(2);
      expect(paginator().first).toBe(24);
    });

    it('should load the projects again on retry when they cannot be loaded', async () => {
      projectService.getProjects.mockReturnValue(throwError(() => new Error('unavailable')));
      await setUp();
      projectService.getProjects.mockReturnValue(page([modularHub, homelab]));

      await retry();

      expect(loadError()).toBeUndefined();
      expect(shownProjects()).toEqual([modularHub, homelab]);
    });

    it('should keep the projects already shown when another page cannot be loaded', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      projectService.getProjects.mockReturnValue(throwError(() => new Error('unavailable')));

      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();

      expect(loadError()).toBeUndefined();
      expect(shownProjects()).toEqual([modularHub, homelab]);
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

  describe('other projects', () => {
    function viewSelector() {
      return fixture.debugElement.query(By.directive(SelectButton));
    }

    async function openOthers() {
      viewSelector().injector.get(NgModel).viewToModelUpdate('others');
      await fixture.whenStable();
    }

    function joinableCards(): JoinableProjectCardComponent[] {
      return fixture.debugElement
        .queryAll(By.directive(JoinableProjectCardComponent))
        .map((debug) => debug.componentInstance);
    }

    async function join() {
      joinableCards()[0].join.emit(website);
      await fixture.whenStable();
    }

    it('should offer the other projects only with the join permission', async () => {
      granted = [TaskdulePermissions.PROJECT_CREATE];

      await setUp();

      expect(viewSelector()).toBeNull();
    });

    it('should show the first page of the projects that can be joined', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();

      await openOthers();

      expect(projectService.getJoinableProjects.mock.lastCall![0].offset).toBe(0);
      expect(joinableCards().map((card) => card.project())).toEqual([website]);
      expect(shownProjects()).toEqual([]);
    });

    it('should ignore the projects of the previous view when they arrive late', async () => {
      const late = new Subject<HttpResponse<ProjectResponse[] | null>>();
      projectService.getProjects.mockReturnValue(late);
      await setUp();
      await openOthers();

      late.next(new HttpResponse({ body: [modularHub], headers: new HttpHeaders() }));
      await fixture.whenStable();

      expect(shownProjects()).toEqual([]);
      expect(joinableCards()).toHaveLength(1);
    });

    it('should open the tasks of the project once joined', async () => {
      await setUp();
      const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
      await openOthers();

      await join();

      expect(projectMemberService.joinProject).toHaveBeenCalledExactlyOnceWith(website.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.project-list.join-message',
      );
      expect(navigate).toHaveBeenCalledWith(['/taskdule', 'projects', website.id, 'tasks']);
    });

    it('should allow to join again when the project cannot be joined', async () => {
      const response = new Subject<void>();
      projectMemberService.joinProject.mockReturnValue(response);
      await setUp();
      const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
      await openOthers();
      await join();
      expect(joinableCards()[0].joining()).toBe(true);

      response.error(new Error('conflict'));
      await fixture.whenStable();

      expect(joinableCards()[0].joining()).toBe(false);
      expect(joinableCards()[0].disabled()).toBe(false);
      expect(notifications.success).not.toHaveBeenCalled();
      expect(navigate).not.toHaveBeenCalled();
    });

    it('should go back to the own projects when a project is created', async () => {
      await setUp();
      await openOthers();
      button(NEW_PROJECT)!.onClick.emit(new MouseEvent('click'));

      confirmed.next(modularHub);
      await fixture.whenStable();

      expect(shownProjects()).toEqual([modularHub, homelab]);
      expect(joinableCards()).toEqual([]);
    });
  });

  describe('add', () => {
    it('should not show the new project button without the create permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];

      await setUp();

      expect(button(NEW_PROJECT)).toBeUndefined();
    });

    it('should reload the first page only once a project is created', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      button(NEW_PROJECT)!.onClick.emit(new MouseEvent('click'));
      expect(lastCriteria().offset).toBe(24);

      confirmed.next(modularHub);
      await fixture.whenStable();

      expect(lastCriteria().offset).toBe(0);
      expect(paginator().first).toBe(0);
    });
  });

  describe('tasks', () => {
    it('should open the tasks of the project of the card', async () => {
      await setUp();

      const link = fixture.debugElement
        .query(By.directive(ProjectCardComponent))
        .query(By.directive(RouterLink))
        .injector.get(RouterLink);

      expect(link.urlTree?.toString()).toBe(`/taskdule/projects/${modularHub.id}/tasks`);
    });
  });

  describe('permissions', () => {
    it('should allow to edit but not to delete a project with only the update permission', async () => {
      projectService.getProjects.mockReturnValue(
        page([
          projectWith('web-id', 'Website', 'WEB', MEMBER_ROLE, [ProjectPermission.ProjectUpdate]),
        ]),
      );

      await setUp();

      expect(menuItem(EDIT)).toBeDefined();
      expect(menuItem(DELETE)).toBeUndefined();
    });

    it('should not allow to delete a project with a system role other than admin', async () => {
      projectService.getProjects.mockReturnValue(
        page([projectWith('web-id', 'Website', 'WEB', SYSTEM_ROLE, ADMIN_PERMISSIONS)]),
      );

      await setUp();

      expect(menuItem(EDIT)).toBeDefined();
      expect(menuItem(DELETE)).toBeUndefined();
    });

    it('should not allow to edit or delete a project without permissions on it', async () => {
      projectService.getProjects.mockReturnValue(
        page([projectWith('web-id', 'Website', 'WEB', MEMBER_ROLE, MEMBER_PERMISSIONS)]),
      );

      await setUp();

      expect(shownProjects()).toHaveLength(1);
      expect(menuItem(EDIT)).toBeUndefined();
      expect(menuItem(DELETE)).toBeUndefined();
    });
  });

  describe('edit', () => {
    it('should reload the current page only once the project of the card is updated', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      menuItem(EDIT)!.command!({});
      expect(projectDialogs.edit).toHaveBeenCalledWith(modularHub);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore);

      confirmed.next(modularHub);
      await fixture.whenStable();

      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().offset).toBe(24);
    });
  });

  describe('delete', () => {
    it('should reload the current page only once the project of the card is deleted', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 42));
      await setUp();
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      const loadsBefore = projectService.getProjects.mock.calls.length;
      menuItem(DELETE)!.command!({});
      expect(projectDialogs.delete).toHaveBeenCalledWith(modularHub);
      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore);

      confirmed.next(modularHub);
      await fixture.whenStable();

      expect(projectService.getProjects).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().offset).toBe(24);
    });

    it('should go back to the previous page when the last project of a page is deleted', async () => {
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 25));
      await setUp();
      projectService.getProjects.mockReturnValue(page([modularHub], 25));
      paginator().onPageChange.emit({ first: 24, rows: PAGE_SIZE });
      await fixture.whenStable();
      menuItem(DELETE)!.command!({});
      projectService.getProjects.mockReturnValue(page([modularHub, homelab], 24));

      confirmed.next(modularHub);
      await fixture.whenStable();

      expect(lastCriteria().offset).toBe(12);
      expect(paginator().first).toBe(12);
    });
  });
});
