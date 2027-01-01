import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { ProjectMemberResponse } from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectMemberRemoveComponent } from 'app/modules/taskdule/pages/project-member-remove/project-member-remove.component';
import { MEMBER_ROLE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectMemberRemoveComponent', () => {
  const REMOVE = 'modules.taskdule.pages.project-member-remove.other.confirm';
  const CANCEL = 'general.button.label.cancel';
  const projectId = 'project-id' as UUID;
  const member: ProjectMemberResponse = {
    userId: 'user-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'm.rossi',
    role: MEMBER_ROLE,
  };

  let fixture: ComponentFixture<ProjectMemberRemoveComponent>;
  let closedWith: unknown[];
  let projectMemberService: { removeMember: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    const ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    projectMemberService = { removeMember: vi.fn().mockReturnValue(of(null)) };

    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: AccountService, useValue: { account: () => null } },
        {
          provide: DynamicDialogConfig,
          useValue: { data: { projectId, member, isCurrentUser: false } },
        },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: ProjectMemberService, useValue: projectMemberService },
      ],
    });
    fixture = TestBed.createComponent(ProjectMemberRemoveComponent);
    await fixture.whenStable();
  });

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

  it('should remove the member and close with it', async () => {
    await click(REMOVE);

    expect(projectMemberService.removeMember).toHaveBeenCalledWith(projectId, member.userId);
    expect(closedWith).toEqual([member]);
  });

  it('should stay open and allow to remove again when the member cannot be removed', async () => {
    projectMemberService.removeMember.mockReturnValue(throwError(() => new Error('last admin')));

    await click(REMOVE);

    expect(closedWith).toEqual([]);
    expect(button(REMOVE).loading).toBe(false);
  });

  it('should close without removing', async () => {
    await click(CANCEL);

    expect(projectMemberService.removeMember).not.toHaveBeenCalled();
    expect(closedWith).toEqual([undefined]);
  });
});
