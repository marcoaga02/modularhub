import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { TreeNode } from 'primeng/api';
import { Button } from 'primeng/button';
import { Tree } from 'primeng/tree';
import { Observable, of, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import { ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { ProjectRoleDetailComponent } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.component';
import { ProjectRoleListComponent } from 'app/modules/taskdule/pages/project-role-list/project-role-list.component';
import {
  ADMIN_ROLE_RESPONSE,
  MEMBER_ROLE_RESPONSE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectRoleListComponent', () => {
  const NEW_ROLE = 'modules.taskdule.pages.project-role-list.new-role';
  const admin = ADMIN_ROLE_RESPONSE;
  const member = MEMBER_ROLE_RESPONSE;
  const reviewer: ProjectRoleResponse = { ...member, id: 'reviewer-role-id' as UUID };

  let fixture: ComponentFixture<ProjectRoleListComponent>;
  let getRoles: Mock<() => Observable<ProjectRoleResponse[]>>;
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;

  function createComponent(roles: Observable<ProjectRoleResponse[]>) {
    getRoles = vi.fn().mockReturnValue(roles);
    confirmDialog = mockConfirmDialog();
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService({ lang: 'en' }),
        { provide: ProjectRoleService, useValue: { getRoles } },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: NotificationService, useValue: { success: vi.fn() } },
      ],
    });
    fixture = TestBed.createComponent(ProjectRoleListComponent);
  }

  async function setUp() {
    createComponent(of([member, admin]));
    await fixture.whenStable();
  }

  function loadError(): LoadErrorComponent | undefined {
    return fixture.debugElement.query(By.directive(LoadErrorComponent))?.componentInstance;
  }

  async function retry() {
    loadError()!.retry.emit();
    await fixture.whenStable();
  }

  function tree(): Tree {
    return fixture.debugElement.query(By.directive(Tree)).componentInstance;
  }

  function shownIds(): (string | undefined)[] {
    return tree().value.map((node: TreeNode) => node.key);
  }

  function selectedId(): string | undefined {
    return (tree().selection() as TreeNode | null)?.key;
  }

  function detail(): ProjectRoleDetailComponent {
    return fixture.debugElement.query(By.directive(ProjectRoleDetailComponent)).componentInstance;
  }

  async function select(role: ProjectRoleResponse | null) {
    tree().selection.set(tree().value.find((node: TreeNode) => node.key === role?.id) ?? null);
    await fixture.whenStable();
  }

  async function clickNewRole() {
    fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find(({ label }) => label === NEW_ROLE)!
      .onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  function makeDetailDirty() {
    vi.spyOn(detail(), 'hasChanges').mockReturnValue(true);
  }

  async function resolveDiscard(confirmed: boolean) {
    confirmDialog.confirmDiscardChanges.mock.lastCall![confirmed ? 0 : 1]();
    await fixture.whenStable();
  }

  it('should show the admin role first and open its detail', async () => {
    await setUp();

    expect(shownIds()).toEqual([admin.id, member.id]);
    expect(selectedId()).toBe(admin.id);
    expect(detail().role()?.id).toBe(admin.id);
  });

  it('should load the roles again on retry when they cannot be loaded', async () => {
    createComponent(throwError(() => new Error('unavailable')));
    await fixture.whenStable();
    getRoles.mockReturnValue(of([member, admin]));

    await retry();

    expect(loadError()).toBeUndefined();
    expect(shownIds()).toEqual([admin.id, member.id]);
  });

  it('should keep the role selected when it is clicked again', async () => {
    await setUp();
    await select(member);

    await select(null);

    expect(selectedId()).toBe(member.id);
    expect(detail().role()?.id).toBe(member.id);
  });

  it('should add the created role and select it', async () => {
    await setUp();
    await clickNewRole();
    expect(detail().role()).toBeNull();
    expect(selectedId()).toBeUndefined();

    detail().saved.emit(reviewer);
    await fixture.whenStable();

    expect(shownIds()).toContain(reviewer.id);
    expect(selectedId()).toBe(reviewer.id);
    expect(detail().role()?.id).toBe(reviewer.id);
  });

  it('should go back to the selected role when the creation is cancelled', async () => {
    await setUp();
    await select(member);
    await clickNewRole();

    detail().cancelled.emit();
    await fixture.whenStable();

    expect(detail().role()?.id).toBe(member.id);
  });

  it('should remove the deleted role and select the first one', async () => {
    await setUp();
    await select(member);

    detail().deleted.emit({ ...member, label: 'Member' });
    await fixture.whenStable();

    expect(shownIds()).toEqual([admin.id]);
    expect(selectedId()).toBe(admin.id);
  });

  describe('unsaved changes', () => {
    beforeEach(async () => {
      await setUp();
      await select(member);
      makeDetailDirty();
    });

    it('should select another role only once the discard is confirmed', async () => {
      await select(admin);
      expect(detail().role()?.id).toBe(member.id);

      await resolveDiscard(true);

      expect(detail().role()?.id).toBe(admin.id);
    });

    it('should keep the edited role selected when the discard is rejected', async () => {
      await select(admin);

      await resolveDiscard(false);

      expect(detail().role()?.id).toBe(member.id);
      expect(selectedId()).toBe(member.id);
    });

    it('should keep the new role open when new role is clicked again', async () => {
      await clickNewRole();
      await resolveDiscard(true);
      const creating = detail();
      makeDetailDirty();
      confirmDialog.confirmDiscardChanges.mockClear();

      await clickNewRole();

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(detail()).toBe(creating);
    });

    it('should block the page unload', () => {
      const event = new Event('beforeunload', { cancelable: true });

      window.dispatchEvent(event);

      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
      expect(event.defaultPrevented).toBe(true);
    });
  });
});
