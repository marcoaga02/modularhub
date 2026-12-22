import { Routes } from '@angular/router';
import { UUID } from 'app/core/api/models/uuid';
import { AppNavItem } from 'app/core/routing/app-nav';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

export const PROJECT_LIST_URL = '/taskdule';

export function projectWorkflowUrl(projectId: UUID): string[] {
  return [PROJECT_LIST_URL, 'projects', projectId, 'workflow'];
}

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
    path: 'projects/:uuid/workflow',
    loadComponent: () =>
      import('app/modules/taskdule/pages/project-workflow/project-workflow.component').then(
        (m) => m.ProjectWorkflowComponent,
      ),
    canDeactivate: [unsavedChangesGuard],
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
