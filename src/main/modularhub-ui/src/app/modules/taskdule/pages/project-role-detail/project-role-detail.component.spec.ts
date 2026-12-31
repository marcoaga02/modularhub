import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import { ProjectPermission, ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { ProjectRoleDetailComponent } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.component';
import { ProjectRoleItem } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.utils';
import {
  ADMIN_ROLE_RESPONSE,
  MEMBER_ROLE_RESPONSE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectRoleDetailComponent', () => {
  const PAGE = 'modules.taskdule.pages.project-role-detail';
  const SAVE = `${PAGE}.save`;
  const CREATE = `${PAGE}.create`;
  const CANCEL = 'general.button.label.cancel';
  const DELETE = 'general.button.label.delete';
  const EN_NAME = 'translations.en.name';

  const admin: ProjectRoleItem = { ...ADMIN_ROLE_RESPONSE, label: 'Administrator' };
  const member: ProjectRoleItem = { ...MEMBER_ROLE_RESPONSE, label: 'Member' };
  const translations = {
    en: { name: 'Member', description: 'Works on the tasks' },
    it: { name: 'Membro', description: 'Lavora sui task' },
  };
  const failure = throwError(() => new Error('conflict'));

  let fixture: ComponentFixture<ProjectRoleDetailComponent>;
  let projectRoleService: { createRole: Mock; updateRole: Mock; deleteRole: Mock };
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let notifications: { success: Mock };
  let saved: ProjectRoleResponse[];
  let deleted: ProjectRoleItem[];
  let cancelled: Mock<() => void>;

  beforeEach(async () => {
    projectRoleService = {
      createRole: vi.fn().mockReturnValue(of(MEMBER_ROLE_RESPONSE)),
      updateRole: vi.fn().mockReturnValue(of(MEMBER_ROLE_RESPONSE)),
      deleteRole: vi.fn().mockReturnValue(of(null)),
    };
    confirmDialog = mockConfirmDialog();
    notifications = { success: vi.fn() };
    saved = [];
    deleted = [];
    cancelled = vi.fn();
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ProjectRoleService, useValue: projectRoleService },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: NotificationService, useValue: notifications },
      ],
    });
    fixture = TestBed.createComponent(ProjectRoleDetailComponent);
    fixture.componentInstance.saved.subscribe((role) => saved.push(role));
    fixture.componentInstance.deleted.subscribe((role) => deleted.push(role));
    fixture.componentInstance.cancelled.subscribe(cancelled);
    await setRole(member);
  });

  async function setRole(role: ProjectRoleItem | null) {
    fixture.componentRef.setInput('role', role);
    await fixture.whenStable();
  }

  function form(): FormGroup {
    return fixture.debugElement
      .query(By.directive(FormGroupDirective))
      .injector.get(FormGroupDirective).form;
  }

  async function setField(path: string, value: unknown) {
    form().get(path)!.setValue(value);
    await fixture.whenStable();
  }

  function button(label: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label);
  }

  async function click(label: string) {
    button(label)!.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  describe('form', () => {
    it('should refill the form when another role is selected, dropping the edits', async () => {
      await setField(EN_NAME, 'Edited');

      await setRole({ ...member });

      expect(form().getRawValue()).toEqual({
        translations,
        permissions: member.permissions,
      });
      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should show the admin role as read only', async () => {
      await setRole(admin);

      expect(form().disabled).toBe(true);
      expect(button(SAVE)).toBeUndefined();
      expect(button(DELETE)).toBeUndefined();
    });

    it('should start a new role with an empty form', async () => {
      await setRole(admin);

      await setRole(null);

      const empty = { name: '', description: '' };
      expect(form().enabled).toBe(true);
      expect(form().getRawValue()).toEqual({
        translations: { en: empty, it: empty },
        permissions: [],
      });
    });
  });

  describe('save', () => {
    it('should allow to save only while something really changed', async () => {
      expect(button(SAVE)!.disabled).toBe(true);

      await setField('permissions', [ProjectPermission.TaskCreate]);
      expect(button(SAVE)!.disabled).toBe(false);

      await setField('permissions', [...member.permissions].reverse());
      expect(button(SAVE)!.disabled).toBe(true);
    });

    it('should update the role and emit the saved one', async () => {
      await setField('permissions', [ProjectPermission.TaskDelete]);

      await click(SAVE);

      expect(projectRoleService.updateRole).toHaveBeenCalledExactlyOnceWith(member.id, {
        translations: member.translations,
        permissions: [ProjectPermission.TaskDelete],
      });
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${PAGE}.edit-message`);
      expect(saved).toEqual([MEMBER_ROLE_RESPONSE]);
    });

    it('should create the new role and emit it', async () => {
      await setRole(null);
      await setField('translations', translations);
      await setField('permissions', [ProjectPermission.TaskRead]);

      await click(CREATE);

      expect(projectRoleService.createRole).toHaveBeenCalledExactlyOnceWith({
        translations: member.translations,
        permissions: [ProjectPermission.TaskRead],
      });
      expect(projectRoleService.updateRole).not.toHaveBeenCalled();
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${PAGE}.creation-message`);
      expect(saved).toEqual([MEMBER_ROLE_RESPONSE]);
    });

    it('should show the errors instead of saving an invalid role', async () => {
      await setRole(null);

      await click(CREATE);

      expect(projectRoleService.createRole).not.toHaveBeenCalled();
      expect(form().get(EN_NAME)!.touched).toBe(true);
    });

    it('should not save a role without permissions', async () => {
      const scrollIntoView = vi.spyOn(Element.prototype, 'scrollIntoView');
      await setField('permissions', []);

      await click(SAVE);

      expect(projectRoleService.updateRole).not.toHaveBeenCalled();
      expect(form().get('permissions')!.touched).toBe(true);
      expect(scrollIntoView).toHaveBeenCalledOnce();
    });

    it('should allow to save again without emitting when the role cannot be saved', async () => {
      projectRoleService.updateRole.mockReturnValue(failure);
      await setField(EN_NAME, 'Edited');

      await click(SAVE);

      expect(notifications.success).not.toHaveBeenCalled();
      expect(saved).toEqual([]);
      expect(button(SAVE)!.loading).toBe(false);
      expect(form().get(EN_NAME)!.value).toBe('Edited');
    });
  });

  describe('cancel', () => {
    it('should restore the role only once the discard is confirmed', async () => {
      await setField(EN_NAME, 'Edited');

      await click(CANCEL);
      expect(form().get(EN_NAME)!.value).toBe('Edited');
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(form().get(EN_NAME)!.value).toBe('Member');
      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should leave a new role without asking when nothing is typed', async () => {
      await setRole(null);

      await click(CANCEL);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(cancelled).toHaveBeenCalledOnce();
    });
  });

  describe('delete', () => {
    async function confirmDelete() {
      confirmDialog.confirm.mock.lastCall![2]();
      await fixture.whenStable();
    }

    it('should delete the role only once confirmed and emit it', async () => {
      await click(DELETE);
      expect(projectRoleService.deleteRole).not.toHaveBeenCalled();

      await confirmDelete();

      expect(projectRoleService.deleteRole).toHaveBeenCalledExactlyOnceWith(member.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${PAGE}.delete-message`);
      expect(deleted).toEqual([member]);
    });

    it('should show the deletion in progress until it fails, without emitting', async () => {
      const response = new Subject<void>();
      projectRoleService.deleteRole.mockReturnValue(response);
      await click(DELETE);
      await confirmDelete();
      expect(button(DELETE)!.loading).toBe(true);

      response.error(new Error('in use'));
      await fixture.whenStable();

      expect(button(DELETE)!.loading).toBe(false);
      expect(notifications.success).not.toHaveBeenCalled();
      expect(deleted).toEqual([]);
    });

    it('should not allow to delete a role assigned to members', async () => {
      await setRole({ ...member, memberCount: 2 });

      expect(button(DELETE)!.disabled).toBe(true);
    });
  });
});
