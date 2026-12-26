import { Route } from '@angular/router';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { DefaultWorkflowComponent } from 'app/modules/taskdule/pages/default-workflow/default-workflow.component';
import { ProjectListComponent } from 'app/modules/taskdule/pages/project-list/project-list.component';
import { ProjectWorkflowComponent } from 'app/modules/taskdule/pages/project-workflow/project-workflow.component';
import { TaskListComponent } from 'app/modules/taskdule/pages/task-list/task-list.component';
import { projectResolver } from 'app/modules/taskdule/routing/project.resolver';
import {
  PROJECT_SHELL,
  TASKDULE_NAV_ITEMS,
  TASKDULE_ROUTES,
} from 'app/modules/taskdule/taskdule.routes';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

describe('taskdule routes', () => {
  function route(path: string, routes = TASKDULE_ROUTES) {
    return routes.find((r) => r.path === path)!;
  }

  function pages(routes: Route[]): Route[] {
    return routes.flatMap((r) => (r.children ? pages(r.children) : r.loadComponent ? [r] : []));
  }

  const project = route('projects/:uuid');

  it('should lazy load the project list as the module page', async () => {
    expect(await route('').loadComponent!()).toBe(ProjectListComponent);
  });

  it('should load the project once for all its pages and declare its shell context', () => {
    expect(project.resolve).toEqual({ project: projectResolver });
    expect(project.data).toEqual({ shell: PROJECT_SHELL });
  });

  it('should open the tasks of a project by default', () => {
    expect(route('', project.children)).toEqual({
      path: '',
      redirectTo: 'tasks',
      pathMatch: 'full',
    });
  });

  it('should lazy load the tasks and the workflow of a project', async () => {
    expect(await route('tasks', project.children).loadComponent!()).toBe(TaskListComponent);
    expect(await route('workflow', project.children).loadComponent!()).toBe(
      ProjectWorkflowComponent,
    );
  });

  it('should link the project sidebar to its pages and back to the project list', () => {
    expect(PROJECT_SHELL.navItems.map((item) => [item.path, item.permission])).toEqual([
      ['tasks', undefined],
      ['workflow', undefined],
    ]);
    expect(PROJECT_SHELL.back.path).toBe('/taskdule');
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
    ]);
  });

  it('should show the default workflow in the sidebar only with its permission', () => {
    expect(TASKDULE_NAV_ITEMS.map((item) => [item.path, item.permission])).toEqual([
      ['', undefined],
      ['default-workflow', TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE],
    ]);
  });
});
