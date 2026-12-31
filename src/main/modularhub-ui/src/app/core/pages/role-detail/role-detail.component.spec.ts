import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { Button } from 'primeng/button';
import { Select } from 'primeng/select';
import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { RoleService } from 'app/core/api/services/role.service';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { RoleItem } from 'app/core/utils/functions/role-name.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';

describe('RoleDetailComponent', () => {
  const CANCEL = 'general.button.label.cancel';
  const SAVE = 'core.pages.role-detail.save';
  const CREATE = 'core.pages.role-detail.create';
  const SELECT_ALL = 'core.components.role-permissions.select-all';
  const DELETE = 'general.button.label.delete';

  const operators: RoleItem = {
    id: 'operators-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    admin: false,
    system: false,
    translations: [
      { language: Language.En, name: 'Operators', description: 'Daily operations' },
      { language: Language.It, name: 'Operatori', description: 'Operazioni quotidiane' },
    ],
    permissions: ['USER_MANAGEMENT:USER_READ'],
    userCount: 0,
    label: 'Operators',
  };

  const auditors: RoleItem = {
    id: 'auditors-id' as UUID,
    namespace: 'CORE',
    admin: false,
    system: false,
    translations: [
      { language: Language.En, name: 'Auditors', description: 'Periodic checks' },
      { language: Language.It, name: 'Revisori', description: 'Controlli periodici' },
    ],
    permissions: ['CORE:ROLE_MANAGEMENT'],
    userCount: 2,
    label: 'Auditors',
  };

  const admin: RoleItem = {
    id: 'admin-id' as UUID,
    namespace: 'CORE',
    admin: true,
    system: true,
    translations: [
      { language: Language.En, name: 'Administrator', description: 'Full access' },
      { language: Language.It, name: 'Amministratore', description: 'Accesso completo' },
    ],
    permissions: [
      'CORE:ROLE_MANAGEMENT',
      'USER_MANAGEMENT:USER_READ',
      'USER_MANAGEMENT:USER_DELETE',
    ],
    userCount: 1,
    label: 'Administrator',
  };

  const catalog: PermissionGroup[] = [
    { namespace: 'CORE', icon: 'pi pi-server', permissions: ['CORE:ROLE_MANAGEMENT'] },
    {
      namespace: 'USER_MANAGEMENT',
      icon: 'pi pi-user',
      permissions: ['USER_MANAGEMENT:USER_READ', 'USER_MANAGEMENT:USER_DELETE'],
    },
  ];

  const savedRole: RoleResponse = { ...operators, permissions: [] };

  let fixture: ComponentFixture<RoleDetailComponent>;
  let roleService: {
    createRole: ReturnType<typeof vi.fn>;
    updateRole: ReturnType<typeof vi.fn>;
    deleteRole: ReturnType<typeof vi.fn>;
  };
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let notifications: { success: Mock };
  let saved: Mock<(role: RoleResponse) => void>;
  let cancelled: Mock<() => void>;
  let deleted: Mock<(role: RoleItem) => void>;

  beforeEach(async () => {
    confirmDialog = mockConfirmDialog();
    notifications = { success: vi.fn() };
    roleService = {
      createRole: vi.fn().mockReturnValue(of(savedRole)),
      updateRole: vi.fn().mockReturnValue(of(savedRole)),
      deleteRole: vi.fn().mockReturnValue(of(undefined)),
    };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: RoleService, useValue: roleService },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: NotificationService, useValue: notifications },
      ],
    });
    fixture = TestBed.createComponent(RoleDetailComponent);
    saved = vi.fn<(role: RoleResponse) => void>();
    cancelled = vi.fn<() => void>();
    deleted = vi.fn<(role: RoleItem) => void>();
    fixture.componentInstance.saved.subscribe(saved);
    fixture.componentInstance.cancelled.subscribe(cancelled);
    fixture.componentInstance.deleted.subscribe(deleted);
    fixture.componentRef.setInput('catalog', catalog);
    await setRole(operators);
  });

  async function setRole(role: RoleItem | null) {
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

  async function chooseScope(namespace: string) {
    form().get('namespace')!.setValue(namespace);
    const select = fixture.debugElement.query(By.directive(Select)).componentInstance as Select;
    select.onChange.emit({ originalEvent: new Event('change'), value: namespace });
    await fixture.whenStable();
  }

  async function resolveDiscard() {
    confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
    await fixture.whenStable();
  }

  describe('form', () => {
    it('should fill the form with the role', () => {
      expect(form().getRawValue()).toEqual({
        namespace: 'USER_MANAGEMENT',
        translations: {
          en: { name: 'Operators', description: 'Daily operations' },
          it: { name: 'Operatori', description: 'Operazioni quotidiane' },
        },
        permissions: ['USER_MANAGEMENT:USER_READ'],
      });
    });

    it('should refill the form when another role is selected, dropping the edits', async () => {
      await setField('translations.en.name', 'Edited');

      await setRole(auditors);

      expect(form().getRawValue()).toEqual({
        namespace: 'CORE',
        translations: {
          en: { name: 'Auditors', description: 'Periodic checks' },
          it: { name: 'Revisori', description: 'Controlli periodici' },
        },
        permissions: ['CORE:ROLE_MANAGEMENT'],
      });
      expect(form().untouched).toBe(true);
    });

    it('should let a custom role be edited except its scope', () => {
      expect(form().get('translations')!.enabled).toBe(true);
      expect(form().get('permissions')!.enabled).toBe(true);
      expect(form().get('namespace')!.disabled).toBe(true);
    });

    it('should show a system role as read only', async () => {
      await setRole(admin);

      expect(form().disabled).toBe(true);
      expect(button(SAVE)).toBeUndefined();
    });

    it('should enable the form again when a custom role follows a system role', async () => {
      await setRole(admin);

      await setRole(auditors);

      expect(form().get('translations')!.enabled).toBe(true);
      expect(form().get('namespace')!.disabled).toBe(true);
    });

    it('should start a new role with an empty form whose scope can be chosen', async () => {
      await setRole(admin);

      await setRole(null);

      expect(form().getRawValue()).toEqual({
        namespace: '',
        translations: {
          en: { name: '', description: '' },
          it: { name: '', description: '' },
        },
        permissions: [],
      });
      expect(form().enabled).toBe(true);
    });
  });

  describe('permissions', () => {
    it('should clear the selected permissions when the scope changes', async () => {
      await setRole(null);
      await chooseScope('USER_MANAGEMENT');
      await setField('permissions', ['USER_MANAGEMENT:USER_DELETE']);

      await chooseScope('CORE');

      expect(form().get('permissions')!.value).toEqual([]);
    });

    it('should select every permission of a group as a change of the form', async () => {
      await click(SELECT_ALL);

      expect(form().get('permissions')!.value).toEqual([
        'USER_MANAGEMENT:USER_READ',
        'USER_MANAGEMENT:USER_DELETE',
      ]);
      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });
  });

  describe('save', () => {
    it('should update the role with every translation and emit the saved role', async () => {
      await setField('translations.it.name', 'Operatori di turno');
      await setField('permissions', ['USER_MANAGEMENT:USER_DELETE']);

      await click(SAVE);

      expect(roleService.updateRole).toHaveBeenCalledWith('operators-id', {
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
          {
            language: Language.It,
            name: 'Operatori di turno',
            description: 'Operazioni quotidiane',
          },
        ],
        permissions: ['USER_MANAGEMENT:USER_DELETE'],
      });
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'core.pages.role-detail.edit-message',
      );
      expect(saved).toHaveBeenCalledWith(savedRole);
      expect(button(SAVE)!.loading).toBe(false);
    });

    it('should create the role with its scope and emit the created role', async () => {
      await setRole(null);
      await setField('translations.en', { name: 'Operators', description: 'Daily operations' });
      await setField('translations.it', {
        name: 'Operatori',
        description: 'Operazioni quotidiane',
      });
      await chooseScope('USER_MANAGEMENT');
      await setField('permissions', ['USER_MANAGEMENT:USER_DELETE']);

      await click(CREATE);

      expect(roleService.createRole).toHaveBeenCalledWith({
        namespace: 'USER_MANAGEMENT',
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
          { language: Language.It, name: 'Operatori', description: 'Operazioni quotidiane' },
        ],
        permissions: ['USER_MANAGEMENT:USER_DELETE'],
      });
      expect(roleService.updateRole).not.toHaveBeenCalled();
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'core.pages.role-detail.creation-message',
      );
      expect(saved).toHaveBeenCalledWith(savedRole);
    });

    it('should show the errors instead of saving an invalid form', async () => {
      await setField('translations.it.name', '');

      await click(SAVE);

      expect(roleService.updateRole).not.toHaveBeenCalled();
      expect(form().get('translations.it.name')!.touched).toBe(true);
    });

    it('should not save a role without a description', async () => {
      await setField('translations.en.description', '');

      await click(SAVE);

      expect(roleService.updateRole).not.toHaveBeenCalled();
      expect(form().get('translations.en.description')!.touched).toBe(true);
    });

    it('should not save a role without permissions', async () => {
      const scrollIntoView = vi.spyOn(Element.prototype, 'scrollIntoView');
      await setField('permissions', []);

      await click(SAVE);

      expect(roleService.updateRole).not.toHaveBeenCalled();
      expect(form().get('permissions')!.touched).toBe(true);
      expect(scrollIntoView).toHaveBeenCalledOnce();
    });

    it('should not create a role without a scope', async () => {
      await setRole(null);
      await setField('translations.en', { name: 'Operators', description: 'Daily operations' });
      await setField('translations.it', {
        name: 'Operatori',
        description: 'Operazioni quotidiane',
      });

      await click(CREATE);

      expect(roleService.createRole).not.toHaveBeenCalled();
      expect(form().get('namespace')!.touched).toBe(true);
    });

    it('should show the save in progress until the update fails, without emitting', async () => {
      const response = new Subject<RoleResponse>();
      roleService.updateRole.mockReturnValue(response);

      await click(SAVE);
      expect(button(SAVE)!.loading).toBe(true);

      response.error(new Error('conflict'));
      await fixture.whenStable();

      expect(button(SAVE)!.loading).toBe(false);
      expect(notifications.success).not.toHaveBeenCalled();
      expect(saved).not.toHaveBeenCalled();
    });

    it('should not emit when the creation fails', async () => {
      roleService.createRole.mockReturnValue(throwError(() => new Error('conflict')));
      await setRole(null);
      await setField('translations.en', { name: 'Operators', description: 'Daily operations' });
      await setField('translations.it', {
        name: 'Operatori',
        description: 'Operazioni quotidiane',
      });
      await chooseScope('CORE');
      await setField('permissions', ['CORE:ROLE_MANAGEMENT']);

      await click(CREATE);

      expect(roleService.createRole).toHaveBeenCalledOnce();
      expect(saved).not.toHaveBeenCalled();
      expect(button(CREATE)!.loading).toBe(false);
    });
  });

  describe('save button', () => {
    it('should allow to save the role only while something really changed', async () => {
      expect(button(SAVE)!.disabled).toBe(true);

      await setField('translations.en.name', 'Edited');
      expect(button(SAVE)!.disabled).toBe(false);

      await setField('translations.en.name', 'Operators');
      expect(button(SAVE)!.disabled).toBe(true);
    });

    it('should allow to create a role even when nothing is typed', async () => {
      await setRole(null);

      expect(button(CREATE)!.disabled).toBe(false);
    });
  });

  describe('cancel', () => {
    it('should restore the role without asking when nothing really changed', async () => {
      await setField('translations.en.name', 'Edited');
      await setField('translations.en.name', 'Operators');

      await click(CANCEL);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(form().pristine).toBe(true);
    });

    it('should restore the role values when the discard is confirmed', async () => {
      await setField('translations.en.name', 'Edited');
      await setField('permissions', ['USER_MANAGEMENT:USER_READ', 'USER_MANAGEMENT:USER_DELETE']);

      await click(CANCEL);
      expect(form().get('translations.en.name')!.value).toBe('Edited');
      await resolveDiscard();

      expect(form().get('translations.en.name')!.value).toBe('Operators');
      expect(form().get('permissions')!.value).toEqual(['USER_MANAGEMENT:USER_READ']);
      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should emit cancelled without asking for a new role with nothing typed', async () => {
      await setRole(null);

      await click(CANCEL);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(cancelled).toHaveBeenCalledOnce();
    });

    it('should emit cancelled for a new role only when the discard is confirmed', async () => {
      await setRole(null);
      await setField('translations.en.name', 'Operators');

      await click(CANCEL);
      expect(cancelled).not.toHaveBeenCalled();
      await resolveDiscard();

      expect(cancelled).toHaveBeenCalledOnce();
    });
  });

  describe('delete', () => {
    async function confirmDelete() {
      confirmDialog.confirm.mock.lastCall![2]();
      await fixture.whenStable();
    }

    it('should delete the role and emit it only when the deletion is confirmed', async () => {
      await click(DELETE);
      expect(roleService.deleteRole).not.toHaveBeenCalled();

      await confirmDelete();

      expect(roleService.deleteRole).toHaveBeenCalledWith(operators.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'core.pages.role-detail.delete-message',
      );
      expect(deleted).toHaveBeenCalledWith(operators);
    });

    it('should show the deletion in progress until it fails, without emitting', async () => {
      const response = new Subject<void>();
      roleService.deleteRole.mockReturnValue(response);

      await click(DELETE);
      await confirmDelete();
      expect(button(DELETE)!.loading).toBe(true);

      response.error(new Error('conflict'));
      await fixture.whenStable();

      expect(button(DELETE)!.loading).toBe(false);
      expect(notifications.success).not.toHaveBeenCalled();
      expect(deleted).not.toHaveBeenCalled();
    });

    it('should not allow to delete a role assigned to users', async () => {
      await setRole(auditors);

      expect(button(DELETE)!.disabled).toBe(true);
    });

    it('should not allow to delete a system role', async () => {
      await setRole(admin);

      expect(button(DELETE)).toBeUndefined();
    });
  });

  describe('hasChanges', () => {
    it('should have no changes after the role is filled', () => {
      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should have changes after a text changes', async () => {
      await setField('translations.it.description', 'Turni');

      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });

    it('should have changes after a permission changes', async () => {
      await setField('permissions', ['USER_MANAGEMENT:USER_READ', 'USER_MANAGEMENT:USER_DELETE']);

      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });

    it('should have no changes when the original values are restored in another order', async () => {
      await setRole({
        ...operators,
        permissions: ['USER_MANAGEMENT:USER_READ', 'USER_MANAGEMENT:USER_DELETE'],
      });
      await setField('translations.en.name', 'Edited');
      await setField('translations.en.name', 'Operators');
      await setField('permissions', ['USER_MANAGEMENT:USER_DELETE', 'USER_MANAGEMENT:USER_READ']);

      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should have no changes on a system role', async () => {
      await setRole(admin);

      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });
  });
});
