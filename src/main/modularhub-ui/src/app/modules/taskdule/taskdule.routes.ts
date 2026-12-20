import { Routes } from '@angular/router';
import { UUID } from 'app/core/api/models/uuid';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';

export const PROJECT_LIST_URL = '/taskdule';

export const DEFAULT_WORKFLOW_URL = `${PROJECT_LIST_URL}/default-workflow`;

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
