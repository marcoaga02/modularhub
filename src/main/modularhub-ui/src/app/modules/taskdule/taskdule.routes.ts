import { Routes } from '@angular/router';
import {
  AppNavItem,
  Breadcrumb,
  BREADCRUMB_KEY,
  SHELL_CONTEXT_KEY,
  ShellContext,
} from 'app/core/routing/app-nav';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { ProjectRole } from 'app/modules/taskdule/api/generated';
import { adminProjectResolver } from 'app/modules/taskdule/routing/admin-project.resolver';
import { projectResolver } from 'app/modules/taskdule/routing/project.resolver';
import { taskResolver } from 'app/modules/taskdule/routing/task.resolver';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/routing/urls';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

const PROJECT_NAV_ITEMS: AppNavItem[] = [
  { labelKey: 'modules.taskdule.pages.task-list.title', icon: 'pi pi-list', path: 'tasks' },
  {
    labelKey: 'modules.taskdule.pages.project-workflow.title',
    icon: 'pi pi-sitemap',
    path: 'workflow',
  },
];

const PROJECT_SETTINGS_NAV_ITEM: AppNavItem = {
  labelKey: 'modules.taskdule.routes.settings',
  icon: 'pi pi-cog',
  path: 'settings',
  children: [
    { labelKey: 'modules.taskdule.pages.project-general.title', path: 'general' },
    { labelKey: 'modules.taskdule.pages.project-members.title', path: 'members' },
  ],
};

export const PROJECT_SHELL: ShellContext = {
  navItems: ({ project }) =>
    project.role === ProjectRole.Admin
      ? [...PROJECT_NAV_ITEMS, PROJECT_SETTINGS_NAV_ITEM]
      : PROJECT_NAV_ITEMS,
  back: {
    labelKey: 'modules.taskdule.pages.project-list.all-projects',
    icon: 'pi pi-angle-left',
    path: PROJECT_LIST_URL,
  },
};

export const TASKDULE_ROUTES: Routes = [
  {
    path: '',
    data: {
      [BREADCRUMB_KEY]: { label: 'modules.taskdule.pages.project-list.title' } satisfies Breadcrumb,
    },
    loadComponent: () =>
      import('app/modules/taskdule/pages/project-list/project-list.component').then(
        (m) => m.ProjectListComponent,
      ),
    canDeactivate: [unsavedChangesGuard],
  },
  {
    path: 'projects/:projectUuid',
    resolve: { project: projectResolver },
    runGuardsAndResolvers: 'always',
    data: {
      [SHELL_CONTEXT_KEY]: PROJECT_SHELL,
      [BREADCRUMB_KEY]: {
        label: ({ project }) => ({ code: project.code, name: project.name }),
      } satisfies Breadcrumb,
    },
    children: [
      { path: '', redirectTo: 'tasks', pathMatch: 'full' },
      {
        path: 'tasks',
        data: {
          [BREADCRUMB_KEY]: {
            label: 'modules.taskdule.pages.task-list.title',
          } satisfies Breadcrumb,
        },
        children: [
          {
            path: '',
            loadComponent: () =>
              import('app/modules/taskdule/pages/task-list/task-list.component').then(
                (m) => m.TaskListComponent,
              ),
            canDeactivate: [unsavedChangesGuard],
          },
          {
            path: ':taskUuid',
            resolve: { task: taskResolver },
            data: {
              [BREADCRUMB_KEY]: { label: ({ task }) => ({ code: task.key }) } satisfies Breadcrumb,
            },
            loadComponent: () =>
              import('app/modules/taskdule/pages/task-detail/task-detail.component').then(
                (m) => m.TaskDetailComponent,
              ),
            canDeactivate: [unsavedChangesGuard],
          },
        ],
      },
      {
        path: 'workflow',
        data: {
          [BREADCRUMB_KEY]: {
            label: 'modules.taskdule.pages.project-workflow.title',
          } satisfies Breadcrumb,
        },
        loadComponent: () =>
          import('app/modules/taskdule/pages/project-workflow/project-workflow.component').then(
            (m) => m.ProjectWorkflowComponent,
          ),
        canDeactivate: [unsavedChangesGuard],
      },
      {
        path: 'settings',
        data: {
          [BREADCRUMB_KEY]: { label: 'modules.taskdule.routes.settings' } satisfies Breadcrumb,
        },
        resolve: { project: adminProjectResolver },
        runGuardsAndResolvers: 'always',
        children: [
          { path: '', redirectTo: 'general', pathMatch: 'full' },
          {
            path: 'general',
            data: {
              [BREADCRUMB_KEY]: {
                label: 'modules.taskdule.pages.project-general.title',
              } satisfies Breadcrumb,
            },
            loadComponent: () =>
              import('app/modules/taskdule/pages/project-general/project-general.component').then(
                (m) => m.ProjectGeneralComponent,
              ),
            canDeactivate: [unsavedChangesGuard],
          },
          {
            path: 'members',
            data: {
              [BREADCRUMB_KEY]: {
                label: 'modules.taskdule.pages.project-members.title',
              } satisfies Breadcrumb,
            },
            loadComponent: () =>
              import('app/modules/taskdule/pages/project-members/project-members.component').then(
                (m) => m.ProjectMembersComponent,
              ),
            canDeactivate: [unsavedChangesGuard],
          },
        ],
      },
    ],
  },
  {
    path: 'default-workflow',
    data: {
      [BREADCRUMB_KEY]: {
        label: 'modules.taskdule.pages.default-workflow.title',
      } satisfies Breadcrumb,
    },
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
