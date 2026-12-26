import { Routes } from '@angular/router';
import { AppNavItem, SHELL_CONTEXT_KEY, ShellContext } from 'app/core/routing/app-nav';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { ProjectTopbarComponent } from 'app/modules/taskdule/pages/project-topbar/project-topbar.component';
import { projectResolver } from 'app/modules/taskdule/routing/project.resolver';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/routing/urls';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

export const PROJECT_SHELL: ShellContext = {
  navItems: [
    { labelKey: 'modules.taskdule.pages.task-list.title', icon: 'pi pi-list', path: 'tasks' },
    {
      labelKey: 'modules.taskdule.pages.project-workflow.title',
      icon: 'pi pi-sitemap',
      path: 'workflow',
    },
  ],
  back: {
    labelKey: 'modules.taskdule.pages.project-list.all-projects',
    icon: 'pi pi-angle-left',
    path: PROJECT_LIST_URL,
  },
  topbar: ProjectTopbarComponent,
};

export const TASKDULE_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('app/modules/taskdule/pages/project-list/project-list.component').then(
        (m) => m.ProjectListComponent,
      ),
    canDeactivate: [unsavedChangesGuard],
  },
  {
    path: 'projects/:uuid',
    resolve: { project: projectResolver },
    data: { [SHELL_CONTEXT_KEY]: PROJECT_SHELL },
    children: [
      { path: '', redirectTo: 'tasks', pathMatch: 'full' },
      {
        path: 'tasks',
        loadComponent: () =>
          import('app/modules/taskdule/pages/task-list/task-list.component').then(
            (m) => m.TaskListComponent,
          ),
        canDeactivate: [unsavedChangesGuard],
      },
      {
        path: 'workflow',
        loadComponent: () =>
          import('app/modules/taskdule/pages/project-workflow/project-workflow.component').then(
            (m) => m.ProjectWorkflowComponent,
          ),
        canDeactivate: [unsavedChangesGuard],
      },
    ],
  },
  {
    path: 'default-workflow',
    loadComponent: () =>
      import('app/modules/taskdule/pages/default-workflow/default-workflow.component').then(
        (m) => m.DefaultWorkflowComponent,
      ),
    canDeactivate: [unsavedChangesGuard],
  },
];

export const TASKDULE_NAV_ITEMS: AppNavItem[] = [
  { labelKey: 'modules.taskdule.pages.project-list.title', icon: 'pi pi-folder', path: '' },
  {
    labelKey: 'modules.taskdule.pages.default-workflow.title',
    icon: 'pi pi-sitemap',
    path: 'default-workflow',
    permission: TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE,
  },
];
