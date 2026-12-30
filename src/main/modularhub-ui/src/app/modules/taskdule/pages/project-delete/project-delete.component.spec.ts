import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { ProjectDeleteComponent } from 'app/modules/taskdule/pages/project-delete/project-delete.component';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectDeleteComponent', () => {
  const DELETE = 'modules.taskdule.pages.project-delete.delete';
  const CANCEL = 'general.button.label.cancel';

  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };

  let fixture: ComponentFixture<ProjectDeleteComponent>;
  let closedWith: unknown[];
  let projectService: { deleteProject: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    const ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    projectService = { deleteProject: vi.fn().mockReturnValue(of(undefined)) };

    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: DynamicDialogConfig, useValue: { data: { project } } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: ProjectService, useValue: projectService },
      ],
    });
    fixture = TestBed.createComponent(ProjectDeleteComponent);
    await fixture.whenStable();
  });

  async function type(text: string) {
    fixture.debugElement.query(By.directive(NgModel)).injector.get(NgModel).viewToModelUpdate(text);
    await fixture.whenStable();
  }

  function button(label: string): Button {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label)!;
  }

  async function click(label: string) {
    button(label).onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  it('should allow to delete only once the project name is typed', async () => {
    expect(button(DELETE).disabled).toBe(true);

    await type('modularhub');
    expect(button(DELETE).disabled).toBe(true);

    await type('ModularHub');
    expect(button(DELETE).disabled).toBe(false);
  });

  it('should delete the project and close with it', async () => {
    await type('ModularHub');

    await click(DELETE);

    expect(projectService.deleteProject).toHaveBeenCalledWith(project.id);
    expect(closedWith).toEqual([project]);
  });

  it('should stay open and allow to delete again when the project cannot be deleted', async () => {
    projectService.deleteProject.mockReturnValue(throwError(() => new Error('not found')));
    await type('ModularHub');

    await click(DELETE);

    expect(closedWith).toEqual([]);
    expect(button(DELETE).loading).toBe(false);
  });

  it('should close without deleting', async () => {
    await type('ModularHub');

    await click(CANCEL);

    expect(projectService.deleteProject).not.toHaveBeenCalled();
    expect(closedWith).toEqual([undefined]);
  });
});
