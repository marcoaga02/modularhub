import { UUID } from 'app/core/api/models/uuid';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { DefaultWorkflowComponent } from 'app/modules/taskdule/pages/default-workflow/default-workflow.component';
import { ProjectListComponent } from 'app/modules/taskdule/pages/project-list/project-list.component';
import { ProjectWorkflowComponent } from 'app/modules/taskdule/pages/project-workflow/project-workflow.component';
import { projectWorkflowUrl, TASKDULE_ROUTES } from 'app/modules/taskdule/taskdule.routes';

describe('taskdule routes', () => {
  function route(path: string) {
    return TASKDULE_ROUTES.find((r) => r.path === path)!;
  }

  it('should lazy load the project list as the module page', async () => {
    expect(await route('').loadComponent!()).toBe(ProjectListComponent);
  });

  it('should lazy load the workflow of a project', async () => {
    expect(await route('projects/:uuid/workflow').loadComponent!()).toBe(ProjectWorkflowComponent);
  });

  it('should lazy load the default workflow', async () => {
    expect(await route('default-workflow').loadComponent!()).toBe(DefaultWorkflowComponent);
  });

  it('should protect every page from unsaved changes', () => {
    expect(TASKDULE_ROUTES.map((r) => r.canDeactivate)).toEqual([
      [unsavedChangesGuard],
      [unsavedChangesGuard],
      [unsavedChangesGuard],
    ]);
  });

  it('should build the url of the workflow page of a project', () => {
    expect(projectWorkflowUrl('project-id' as UUID)).toEqual([
      '/taskdule',
      'projects',
      'project-id',
      'workflow',
    ]);
  });
});
