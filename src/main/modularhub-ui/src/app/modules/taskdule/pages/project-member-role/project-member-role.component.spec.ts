import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectMemberResponse,
  ProjectResponse,
  ProjectRole,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectMemberRoleComponent } from 'app/modules/taskdule/pages/project-member-role/project-member-role.component';
import { ProjectRoleOptionsComponent } from 'app/modules/taskdule/pages/project-role-options/project-role-options.component';

describe('ProjectMemberRoleComponent', () => {
  const SAVE = 'modules.taskdule.pages.project-member-role.save';
  const CANCEL = 'general.button.label.cancel';
  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    code: 'MH',
    role: ProjectRole.Admin,
  };
  const member: ProjectMemberResponse = {
    userId: 'user-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'm.rossi',
    role: ProjectRole.Member,
  };
  const updated = { ...member, role: ProjectRole.Admin };

  let fixture: ComponentFixture<ProjectMemberRoleComponent>;
  let closedWith: unknown[];
  let projectMemberService: { updateRole: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    const ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    projectMemberService = { updateRole: vi.fn().mockReturnValue(of(updated)) };

    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: DynamicDialogConfig, useValue: { data: { project, member } } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: ProjectMemberService, useValue: projectMemberService },
      ],
    });
    fixture = TestBed.createComponent(ProjectMemberRoleComponent);
    await fixture.whenStable();
  });

  async function choose(role: ProjectRole) {
    const options: ProjectRoleOptionsComponent = fixture.debugElement.query(
      By.directive(ProjectRoleOptionsComponent),
    ).componentInstance;
    options.control().setValue(role);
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

  it('should allow to save only a different role', async () => {
    expect(button(SAVE).disabled).toBe(true);

    await choose(ProjectRole.Admin);
    expect(button(SAVE).disabled).toBe(false);

    await choose(ProjectRole.Member);
    expect(button(SAVE).disabled).toBe(true);
  });

  it('should save the chosen role and close with the updated member', async () => {
    await choose(ProjectRole.Admin);

    await click(SAVE);

    expect(projectMemberService.updateRole).toHaveBeenCalledWith(
      project.id,
      member.userId,
      ProjectRole.Admin,
    );
    expect(closedWith).toEqual([updated]);
  });

  it('should stay open and allow to save again when the role cannot be saved', async () => {
    projectMemberService.updateRole.mockReturnValue(throwError(() => new Error('last admin')));
    await choose(ProjectRole.Admin);

    await click(SAVE);

    expect(closedWith).toEqual([]);
    expect(button(SAVE).loading).toBe(false);
  });

  it('should close without saving', async () => {
    await choose(ProjectRole.Admin);

    await click(CANCEL);

    expect(projectMemberService.updateRole).not.toHaveBeenCalled();
    expect(closedWith).toEqual([undefined]);
  });
});
