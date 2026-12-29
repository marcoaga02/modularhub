import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Route, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { ShellContextService } from 'app/core/routing/shell-context.service';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { findBreadcrumbs } from 'app/core/utils/functions/route.utils';
import { ProjectResponse, ProjectRole } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { DefaultWorkflowComponent } from 'app/modules/taskdule/pages/default-workflow/default-workflow.component';
import { ProjectGeneralComponent } from 'app/modules/taskdule/pages/project-general/project-general.component';
import { ProjectListComponent } from 'app/modules/taskdule/pages/project-list/project-list.component';
import { ProjectMembersComponent } from 'app/modules/taskdule/pages/project-members/project-members.component';
import { ProjectWorkflowComponent } from 'app/modules/taskdule/pages/project-workflow/project-workflow.component';
import { TaskDetailComponent } from 'app/modules/taskdule/pages/task-detail/task-detail.component';
import { TaskListComponent } from 'app/modules/taskdule/pages/task-list/task-list.component';
import { projectResolver } from 'app/modules/taskdule/routing/project.resolver';
import { taskResolver } from 'app/modules/taskdule/routing/task.resolver';
import {
  PROJECT_SHELL,
  TASKDULE_NAV_ITEMS,
  TASKDULE_ROUTES,
} from 'app/modules/taskdule/taskdule.routes';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

@Component({ template: '' })
class PageStub {}

describe('taskdule routes', () => {
  function route(path: string, routes = TASKDULE_ROUTES) {
    return routes.find((r) => r.path === path)!;
  }

  function pages(routes: Route[]): Route[] {
    return routes.flatMap((r) => (r.children ? pages(r.children) : r.loadComponent ? [r] : []));
  }

  function navPaths(role: ProjectRole): string[] {
    return PROJECT_SHELL.navItems({ project: { role } }).map((item) => item.path);
  }

  const project = route('projects/:projectUuid');

  it('should lazy load the project list as the module page', async () => {
    expect(await route('').loadComponent!()).toBe(ProjectListComponent);
  });

  it('should load the project once for all its pages and declare its shell context', () => {
    expect(project.resolve).toEqual({ project: projectResolver });
    expect(project.data).toMatchObject({ shell: PROJECT_SHELL });
  });

  it('should open the tasks of a project by default', () => {
    expect(route('', project.children)).toEqual({
      path: '',
      redirectTo: 'tasks',
      pathMatch: 'full',
    });
  });

  it('should lazy load the tasks and the workflow of a project', async () => {
    const tasks = route('tasks', project.children);

    expect(await route('', tasks.children).loadComponent!()).toBe(TaskListComponent);
    expect(await route('workflow', project.children).loadComponent!()).toBe(
      ProjectWorkflowComponent,
    );
  });

  it('should load the task before its lazy loaded page', async () => {
    const task = route(':taskUuid', route('tasks', project.children).children);

    expect(task.resolve).toEqual({ task: taskResolver });
    expect(await task.loadComponent!()).toBe(TaskDetailComponent);
  });

  it('should link the project sidebar to its pages and back to the project list', () => {
    expect(navPaths(ProjectRole.Member)).toEqual(['tasks', 'workflow']);
    expect(PROJECT_SHELL.back.path).toBe('/taskdule');
  });

  it('should show the project settings in the sidebar only to the project admins', () => {
    expect(navPaths(ProjectRole.Admin)).toEqual(['tasks', 'workflow', 'settings']);
    expect(
      PROJECT_SHELL.navItems({ project: { role: ProjectRole.Admin } })
        .at(-1)!
        .children!.map((child) => child.path),
    ).toEqual(['general', 'members']);
  });

  it('should lazy load the settings pages of a project', async () => {
    const settings = route('settings', project.children);

    expect(await route('general', settings.children).loadComponent!()).toBe(
      ProjectGeneralComponent,
    );
    expect(await route('members', settings.children).loadComponent!()).toBe(
      ProjectMembersComponent,
    );
  });

  it('should lazy load the default workflow', async () => {
    expect(await route('default-workflow').loadComponent!()).toBe(DefaultWorkflowComponent);
  });

  it('should protect every page from unsaved changes', () => {
    expect(pages(TASKDULE_ROUTES).map((r) => r.canDeactivate)).toEqual([
      [unsavedChangesGuard],
      [unsavedChangesGuard],
      [unsavedChangesGuard],
      [unsavedChangesGuard],
      [unsavedChangesGuard],
      [unsavedChangesGuard],
      [unsavedChangesGuard],
    ]);
  });

  it('should show the default workflow in the sidebar only with its permission', () => {
    expect(TASKDULE_NAV_ITEMS.map((item) => [item.path, item.permission])).toEqual([
      ['', undefined],
      ['default-workflow', TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE],
    ]);
  });

  describe('project settings navigation', () => {
    const projectUrl = '/taskdule/projects/project-id';
    const admin: ProjectResponse = {
      id: 'project-id' as UUID,
      name: 'ModularHub',
      code: 'MH',
      role: ProjectRole.Admin,
    };
    const member: ProjectResponse = { ...admin, role: ProjectRole.Member };

    function withStubPages(routes: Route[]): Route[] {
      return routes.map((r) => ({
        ...r,
        ...(r.children && { children: withStubPages(r.children) }),
        ...(r.loadComponent && { loadComponent: () => PageStub }),
      }));
    }

    let projectService: { getProject: ReturnType<typeof vi.fn> };
    let router: Router;
    let harness: RouterTestingHarness;

    beforeEach(async () => {
      projectService = { getProject: vi.fn().mockReturnValue(of(admin)) };
      TestBed.configureTestingModule({
        providers: [
          provideRouter([{ path: 'taskdule', children: withStubPages(TASKDULE_ROUTES) }]),
          { provide: ProjectService, useValue: projectService },
          { provide: AccountService, useValue: { account: signal({ permissions: [] }) } },
        ],
      });
      router = TestBed.inject(Router);
      harness = await RouterTestingHarness.create();
    });

    function reload() {
      return router.navigate([], { onSameUrlNavigation: 'reload' });
    }

    it('should open the general page for an admin', async () => {
      await harness.navigateByUrl(`${projectUrl}/settings`);

      expect(router.url).toBe(`${projectUrl}/settings/general`);
    });

    it.each([
      ['tasks', [false, false]],
      ['workflow', [true, false]],
      ['settings/general', [true, false, false]],
      ['settings/members', [true, true, false]],
    ])('should link the breadcrumbs of %s only to other pages', async (path, links) => {
      await harness.navigateByUrl(`${projectUrl}/${path}`);

      const breadcrumbs = findBreadcrumbs(router.routerState.root);
      expect(breadcrumbs.map((breadcrumb) => !!breadcrumb.linkTo)).toEqual(links);
    });

    it('should send a member to the tasks', async () => {
      projectService.getProject.mockReturnValue(of(member));

      await harness.navigateByUrl(`${projectUrl}/settings/members`);

      expect(router.url).toBe(`${projectUrl}/tasks`);
    });

    it('should show the edited project in the breadcrumbs after a reload', async () => {
      await harness.navigateByUrl(`${projectUrl}/settings/general`);
      const renamed = { ...admin, name: 'Hub' };
      projectService.getProject.mockReturnValue(of(renamed));

      await reload();

      expect(router.url).toBe(`${projectUrl}/settings/general`);
      expect(findBreadcrumbs(router.routerState.root)[0].element).toEqual({
        code: 'MH',
        name: 'Hub',
      });
    });

    it('should leave the settings after a reload when the user is no longer an admin', async () => {
      const shell = TestBed.inject(ShellContextService);
      await harness.navigateByUrl(`${projectUrl}/settings/members`);
      projectService.getProject.mockReturnValue(of(member));

      await reload();

      expect(router.url).toBe(`${projectUrl}/tasks`);
      expect(shell.context()?.navItems.map((item) => item.path)).toEqual(['tasks', 'workflow']);
    });
  });
});
