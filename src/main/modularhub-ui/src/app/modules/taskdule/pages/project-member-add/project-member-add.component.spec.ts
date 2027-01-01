import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective, NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import {
  ProjectMemberCandidateResponse,
  ProjectResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { ProjectMemberAddComponent } from 'app/modules/taskdule/pages/project-member-add/project-member-add.component';
import { ProjectRoleOptionsComponent } from 'app/modules/taskdule/pages/project-role-options/project-role-options.component';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
  MEMBER_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectMemberAddComponent', () => {
  const ADD = 'modules.taskdule.pages.project-member-add.add';
  const CANCEL = 'general.button.label.cancel';
  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };
  const mario = candidate('Mario', 'Rossi');
  const luisa = candidate('Luisa', 'Bianchi');
  const added = [{ ...mario, role: MEMBER_ROLE }];

  function candidate(firstname: string, lastname: string): ProjectMemberCandidateResponse {
    return { userId: `${firstname}-id` as UUID, firstname, lastname, username: firstname };
  }

  let fixture: ComponentFixture<ProjectMemberAddComponent>;
  let ref: DynamicDialogRef;
  let closedWith: unknown[];
  let projectMemberService: {
    getCandidates: ReturnType<typeof vi.fn>;
    addMembers: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    projectMemberService = {
      getCandidates: vi.fn().mockReturnValue(of([luisa, mario])),
      addMembers: vi.fn().mockReturnValue(of(added)),
    };
  });

  function createComponent() {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: AccountService, useValue: { account: () => null } },
        { provide: DynamicDialogConfig, useValue: { data: { project } } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: ProjectMemberService, useValue: projectMemberService },
        { provide: ProjectRoleService, useValue: { getRoles: () => of([]) } },
      ],
    });
    fixture = TestBed.createComponent(ProjectMemberAddComponent);
  }

  async function setUp() {
    createComponent();
    await fixture.whenStable();
  }

  function form(): FormGroup {
    return fixture.debugElement
      .query(By.directive(FormGroupDirective))
      .injector.get(FormGroupDirective).form;
  }

  function shownIds(): UUID[] {
    return fixture.debugElement
      .queryAll(By.directive(Checkbox))
      .map((debug) => (debug.componentInstance as Checkbox).value);
  }

  async function search(text: string) {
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

  it('should start with nobody and no role selected', async () => {
    await setUp();

    expect(projectMemberService.getCandidates).toHaveBeenCalledWith(project.id);
    expect(shownIds()).toEqual([luisa.userId, mario.userId]);
    expect(form().value).toEqual({ userIds: [], roleId: null });
  });

  it('should keep the selected people while searching for others', async () => {
    await setUp();
    form().patchValue({ userIds: [mario.userId] });

    await search('luisa');

    expect(shownIds()).toEqual([luisa.userId]);
    expect(form().value.userIds).toEqual([mario.userId]);
  });

  it('should add the selected people with the chosen role and close with them', async () => {
    await setUp();
    const value = { userIds: [mario.userId, luisa.userId], roleId: ADMIN_ROLE.id };
    form().setValue(value);

    await click(ADD);

    expect(projectMemberService.addMembers).toHaveBeenCalledWith(project.id, value);
    expect(closedWith).toEqual([added]);
  });

  it('should show the error instead of adding when nobody is selected', async () => {
    await setUp();
    form().patchValue({ roleId: MEMBER_ROLE.id });

    await click(ADD);

    expect(projectMemberService.addMembers).not.toHaveBeenCalled();
    expect(form().controls['userIds'].touched).toBe(true);
    expect(closedWith).toEqual([]);
  });

  it('should show the error instead of adding when no role is selected', async () => {
    await setUp();
    form().patchValue({ userIds: [mario.userId] });

    await click(ADD);

    expect(projectMemberService.addMembers).not.toHaveBeenCalled();
    expect(form().controls['roleId'].touched).toBe(true);
    expect(closedWith).toEqual([]);
  });

  it('should stay open and allow to add again when the people cannot be added', async () => {
    projectMemberService.addMembers.mockReturnValue(throwError(() => new Error('conflict')));
    await setUp();
    form().setValue({ userIds: [mario.userId], roleId: MEMBER_ROLE.id });

    await click(ADD);

    expect(closedWith).toEqual([]);
    expect(button(ADD).loading).toBe(false);
    expect(form().value.userIds).toEqual([mario.userId]);
  });

  it('should close when the candidates cannot be loaded', async () => {
    projectMemberService.getCandidates.mockReturnValue(throwError(() => new Error('unavailable')));

    await setUp();

    expect(closedWith).toEqual([undefined]);
  });

  it('should close when the roles cannot be loaded', async () => {
    await setUp();

    fixture.debugElement
      .query(By.directive(ProjectRoleOptionsComponent))
      .componentInstance.loadFailed.emit();

    expect(closedWith).toEqual([undefined]);
  });

  it('should close without adding', async () => {
    await setUp();
    form().patchValue({ userIds: [mario.userId] });

    await click(CANCEL);

    expect(projectMemberService.addMembers).not.toHaveBeenCalled();
    expect(closedWith).toEqual([undefined]);
  });
});
