import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { ProjectSummaryComponent } from 'app/modules/taskdule/pages/project-summary/project-summary.component';

describe('ProjectSummaryComponent', () => {
  const projectId = 'project-id' as UUID;

  it('should offer to load the summary again when it fails', async () => {
    const getWorkflow = vi.fn().mockReturnValue(throwError(() => new Error('unavailable')));
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: WorkflowService, useValue: { getWorkflow } },
        { provide: ProjectMemberService, useValue: { getMembers: () => of([]) } },
      ],
    });
    const fixture = TestBed.createComponent(ProjectSummaryComponent);
    fixture.componentRef.setInput('projectId', projectId);
    await fixture.whenStable();
    const loadError = () => fixture.debugElement.query(By.directive(LoadErrorComponent));
    expect(loadError()).not.toBeNull();

    getWorkflow.mockReturnValue(of({ states: [], transitions: [] }));
    loadError().componentInstance.retry.emit();
    await fixture.whenStable();

    expect(getWorkflow).toHaveBeenCalledTimes(2);
    expect(getWorkflow).toHaveBeenLastCalledWith(projectId);
    expect(loadError()).toBeNull();
  });
});
