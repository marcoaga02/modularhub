import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { RoleService } from 'app/core/api/services/role.service';
import { RoleItem } from 'app/core/utils/functions/role-name';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

describe('RoleDetailComponent', () => {
  const operators: RoleItem = {
    id: 'operators-id' as UUID,
    system: false,
    translations: [
      { language: Language.En, name: 'Operators', description: 'Daily operations' },
      { language: Language.It, name: 'Operatori' },
    ],
    permissions: ['USER_MANAGEMENT'],
    userCount: 0,
    label: 'Operators',
  };

  const auditors: RoleItem = {
    id: 'auditors-id' as UUID,
    system: false,
    translations: [
      { language: Language.En, name: 'Auditors' },
      { language: Language.It, name: 'Revisori', description: 'Controlli periodici' },
    ],
    permissions: ['ROLE_MANAGEMENT'],
    userCount: 2,
    label: 'Auditors',
  };

  const untranslated: RoleItem = {
    id: 'untranslated-id' as UUID,
    system: false,
    translations: [{ language: Language.En, name: 'Untranslated' }],
    permissions: [],
    userCount: 0,
    label: 'Untranslated',
  };

  const admin: RoleItem = {
    id: 'admin-id' as UUID,
    code: 'ADMIN',
    system: true,
    translations: [
      { language: Language.En, name: 'Administrator' },
      { language: Language.It, name: 'Amministratore' },
    ],
    permissions: ['ROLE_MANAGEMENT', 'USER_MANAGEMENT', 'USER_DELETION'],
    userCount: 1,
    label: 'Administrator',
  };

  const catalog: PermissionGroup[] = [
    { namespace: 'CORE', permissions: ['ROLE_MANAGEMENT'] },
    { namespace: 'USER_MANAGEMENT', permissions: ['USER_MANAGEMENT', 'USER_DELETION'] },
  ];

  const savedRole: RoleResponse = { ...operators, permissions: [] };

  let fixture: ComponentFixture<RoleDetailComponent>;
  let element: HTMLElement;
  let roleService: {
    createRole: ReturnType<typeof vi.fn>;
    updateRole: ReturnType<typeof vi.fn>;
  };
  let confirmDialog: { confirmDiscardChanges: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    confirmDialog = { confirmDiscardChanges: vi.fn() };
    roleService = {
      createRole: vi.fn().mockReturnValue(of(savedRole)),
      updateRole: vi.fn().mockReturnValue(of(savedRole)),
    };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: RoleService, useValue: roleService },
        { provide: ConfirmDialogService, useValue: confirmDialog },
      ],
    });
    fixture = TestBed.createComponent(RoleDetailComponent);
    element = fixture.nativeElement;
    fixture.componentRef.setInput('catalog', catalog);
    await setRole(operators);
  });

  async function setRole(role: RoleItem | null) {
    fixture.componentRef.setInput('role', role);
    await fixture.whenStable();
  }

  function field(id: string): HTMLInputElement {
    return element.querySelector<HTMLInputElement>(`#${id}`)!;
  }

  function checkbox(permission: string): HTMLInputElement {
    return element.querySelector<HTMLInputElement>(`input#${permission}`)!;
  }

  function text(selector: string): string | undefined {
    return element.querySelector(selector)?.textContent.trim();
  }

  function texts(selector: string): string[] {
    return Array.from(element.querySelectorAll(selector)).map((node) => node.textContent.trim());
  }

  function groups(): HTMLElement[] {
    return Array.from(element.querySelectorAll<HTMLElement>('form > .overflow-hidden'));
  }

  function groupBadge(group: HTMLElement): string | undefined {
    return group.querySelector('.rounded.px-2')?.textContent.trim();
  }

  function groupButton(group: HTMLElement): HTMLButtonElement | null {
    return group.querySelector<HTMLButtonElement>('p-button button');
  }

  function footerButton(label: string): HTMLButtonElement {
    return Array.from(element.querySelectorAll<HTMLButtonElement>('footer p-button button')).find(
      (button) => button.textContent.includes(label),
    )!;
  }

  async function type(id: string, value: string) {
    const input = field(id);
    input.value = value;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  }

  async function click(target: HTMLElement) {
    target.click();
    await fixture.whenStable();
  }

  function errors(): string[] {
    return texts('p-message');
  }

  describe('header', () => {
    it('should show the role label and initials', () => {
      expect(text('h2')).toBe('Operators');
      expect(text('header p-avatar')).toBe('O');
      expect(text('header .flex-col > span')).toBe('core.pages.role-detail.edit-role');
      expect(element.querySelector('header p-tag')).toBeNull();
    });
  });

  describe('translations', () => {
    it('should fill the name and description of every language', () => {
      expect(field('name-en').value).toBe('Operators');
      expect(field('description-en').value).toBe('Daily operations');
      expect(field('name-it').value).toBe('Operatori');
      expect(field('description-it').value).toBe('');
    });

    it('should show the current language first', async () => {
      expect(texts('form .font-mono')).toEqual(['en', 'it']);

      await TestBed.inject(TranslateService).use('it');
      await fixture.whenStable();

      expect(texts('form .font-mono')).toEqual(['it', 'en']);
    });

    it('should show the required error when a name is cleared', async () => {
      await type('name-it', '');

      expect(errors()).toEqual(['core.pages.role-detail.errors.required']);
      expect(field('name-it').classList).toContain('p-invalid');
    });

    it('should limit the length of the texts', () => {
      expect(field('name-en').maxLength).toBe(60);
      expect(field('description-en').maxLength).toBe(500);
      expect(field('name-it').maxLength).toBe(60);
      expect(field('description-it').maxLength).toBe(500);
    });
  });

  describe('permissions', () => {
    it('should show a card for every provider with its permissions', () => {
      expect(
        groups().map((group) => group.querySelector('.font-semibold')?.textContent.trim()),
      ).toEqual(['permissions.providers.CORE', 'permissions.providers.USER_MANAGEMENT']);
      expect(texts('label[for="USER_DELETION"] span span')).toEqual([
        'permissions.USER_DELETION',
        'permissions.descriptions.USER_DELETION',
      ]);
      expect(text('label[for="USER_DELETION"] code')).toBe('USER_DELETION');
    });

    it('should check only the permissions of the role', () => {
      expect(checkbox('USER_MANAGEMENT').checked).toBe(true);
      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(false);
      expect(checkbox('USER_DELETION').checked).toBe(false);
    });

    it('should count the selected permissions of every provider and in total', async () => {
      const translateService = TestBed.inject(TranslateService);
      translateService.setTranslation('en', {
        core: {
          pages: { 'role-detail': { 'selected-count': '{{selected}} of {{total}} selected' } },
        },
      });
      await translateService.use('en');
      await fixture.whenStable();

      expect(groups().map(groupBadge)).toEqual(['0/1', '1/2']);
      expect(text('form > .mt-2 > span')).toBe('1 of 3 selected');

      await click(checkbox('ROLE_MANAGEMENT'));

      expect(groups().map(groupBadge)).toEqual(['1/1', '1/2']);
      expect(text('form > .mt-2 > span')).toBe('2 of 3 selected');
    });

    it('should select every permission of a provider', async () => {
      const userGroup = groups()[1];
      expect(groupButton(userGroup)?.textContent).toContain('core.pages.role-detail.select-all');

      await click(groupButton(userGroup)!);

      expect(checkbox('USER_MANAGEMENT').checked).toBe(true);
      expect(checkbox('USER_DELETION').checked).toBe(true);
      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(false);
      expect(groupButton(userGroup)?.textContent).toContain('core.pages.role-detail.deselect-all');
      expect(footerButton('core.pages.role-detail.save').disabled).toBe(false);
    });

    it('should deselect every permission of a fully selected provider', async () => {
      await setRole(auditors);
      const coreGroup = groups()[0];

      await click(groupButton(coreGroup)!);

      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(false);
      expect(groupButton(coreGroup)?.textContent).toContain('core.pages.role-detail.select-all');
    });
  });

  describe('role change', () => {
    it('should refill the form when another role is selected', async () => {
      await type('name-en', 'Edited');

      await setRole(auditors);

      expect(field('name-en').value).toBe('Auditors');
      expect(field('description-en').value).toBe('');
      expect(field('description-it').value).toBe('Controlli periodici');
      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(true);
      expect(checkbox('USER_MANAGEMENT').checked).toBe(false);
      expect(errors()).toEqual([]);
      expect(footerButton('core.pages.role-detail.save').disabled).toBe(true);
    });

    it('should show a system role as read only', async () => {
      await setRole(admin);

      expect(field('name-en').disabled).toBe(true);
      expect(field('description-it').disabled).toBe(true);
      expect(checkbox('ROLE_MANAGEMENT').disabled).toBe(true);
      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(true);
      expect(element.querySelector('header p-tag')).not.toBeNull();
      expect(text('header .flex-col > span')).toBe('core.pages.role-detail.system-role');
      expect(errors()).toEqual(['core.pages.role-detail.system-hint']);
      expect(groups().map(groupButton)).toEqual([null, null]);
      expect(element.querySelector('footer')).toBeNull();
    });

    it('should enable the form again when a custom role follows a system role', async () => {
      await setRole(admin);

      await setRole(auditors);

      expect(field('name-en').disabled).toBe(false);
      expect(checkbox('ROLE_MANAGEMENT').disabled).toBe(false);
      expect(element.querySelector('header p-tag')).toBeNull();
      expect(element.querySelector('footer')).not.toBeNull();
    });
  });

  describe('footer', () => {
    it('should disable cancel and save until the form changes', async () => {
      expect(footerButton('general.button.label.cancel').disabled).toBe(true);
      expect(footerButton('core.pages.role-detail.save').disabled).toBe(true);

      await type('name-en', 'Edited');

      expect(footerButton('general.button.label.cancel').disabled).toBe(false);
      expect(footerButton('core.pages.role-detail.save').disabled).toBe(false);
    });

    it('should restore the role values when the discard is confirmed on cancel', async () => {
      await type('name-en', 'Edited');
      await click(checkbox('ROLE_MANAGEMENT'));

      await click(footerButton('general.button.label.cancel'));
      expect(field('name-en').value).toBe('Edited');
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(field('name-en').value).toBe('Operators');
      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(false);
      expect(footerButton('core.pages.role-detail.save').disabled).toBe(true);
    });

    it('should update the role with every translation and emit the saved role', async () => {
      const saved = vi.fn();
      fixture.componentInstance.saved.subscribe(saved);
      await type('name-it', 'Operatori di turno');
      await click(checkbox('USER_MANAGEMENT'));

      await click(footerButton('core.pages.role-detail.save'));

      expect(roleService.updateRole).toHaveBeenCalledWith('operators-id', {
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
          { language: Language.It, name: 'Operatori di turno', description: '' },
        ],
        permissions: [],
      });
      expect(saved).toHaveBeenCalledWith(savedRole);
      expect(
        footerButton('core.pages.role-detail.save').querySelector('.p-button-loading-icon'),
      ).toBeNull();
    });

    it('should show the errors instead of saving an invalid form', async () => {
      await setRole(untranslated);
      await click(checkbox('ROLE_MANAGEMENT'));

      await click(footerButton('core.pages.role-detail.save'));

      expect(roleService.updateRole).not.toHaveBeenCalled();
      expect(errors()).toEqual(['core.pages.role-detail.errors.required']);
    });

    it('should not emit when the update fails', async () => {
      roleService.updateRole.mockReturnValue(throwError(() => new Error('conflict')));
      const saved = vi.fn();
      fixture.componentInstance.saved.subscribe(saved);
      await type('name-en', 'Edited');

      await click(footerButton('core.pages.role-detail.save'));

      expect(saved).not.toHaveBeenCalled();
      expect(footerButton('core.pages.role-detail.save').disabled).toBe(false);
    });
  });

  describe('unsaved changes', () => {
    it('should have no changes after the role is filled', () => {
      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should have changes after a text or a permission changes', async () => {
      await type('description-it', 'Turni');
      expect(fixture.componentInstance.hasChanges()).toBe(true);

      await type('description-it', '');
      await click(checkbox('ROLE_MANAGEMENT'));
      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });

    it('should have no changes when the original values are restored by hand', async () => {
      await type('name-en', 'Edited');
      await type('name-en', 'Operators');
      await click(checkbox('ROLE_MANAGEMENT'));
      await click(checkbox('USER_MANAGEMENT'));
      await click(checkbox('USER_MANAGEMENT'));
      await click(checkbox('ROLE_MANAGEMENT'));

      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });

    it('should restore without asking when cancel is clicked without real changes', async () => {
      await type('name-en', 'Edited');
      await type('name-en', 'Operators');

      await click(footerButton('general.button.label.cancel'));

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(footerButton('general.button.label.cancel').disabled).toBe(true);
    });

    it('should keep the changes when the discard is rejected on cancel', async () => {
      await type('name-en', 'Edited');

      await click(footerButton('general.button.label.cancel'));

      expect(confirmDialog.confirmDiscardChanges).toHaveBeenCalledOnce();
      expect(field('name-en').value).toBe('Edited');
      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });

    it('should have no changes on a system role', async () => {
      await setRole(admin);

      expect(fixture.componentInstance.hasChanges()).toBe(false);
    });
  });

  describe('create', () => {
    beforeEach(async () => {
      await setRole(admin);
      await setRole(null);
    });

    it('should show the new role header', () => {
      expect(text('h2')).toBe('core.pages.role-detail.new-role');
      expect(text('header .flex-col > span')).toBe('core.pages.role-detail.create-role');
      expect(element.querySelector('header .pi-plus')).not.toBeNull();
      expect(element.querySelector('header p-tag')).toBeNull();
    });

    it('should show an empty and editable form', () => {
      expect(field('name-en').value).toBe('');
      expect(field('description-it').value).toBe('');
      expect(field('name-en').disabled).toBe(false);
      expect(checkbox('ROLE_MANAGEMENT').checked).toBe(false);
      expect(checkbox('ROLE_MANAGEMENT').disabled).toBe(false);
      expect(errors()).toEqual([]);
    });

    it('should enable cancel and disable create until the form changes', async () => {
      expect(footerButton('general.button.label.cancel').disabled).toBe(false);
      expect(footerButton('core.pages.role-detail.create').disabled).toBe(true);

      await type('name-en', 'Operators');

      expect(footerButton('core.pages.role-detail.create').disabled).toBe(false);
    });

    it('should emit cancelled without asking on cancel when nothing was typed', async () => {
      const cancelled = vi.fn();
      fixture.componentInstance.cancelled.subscribe(cancelled);

      await click(footerButton('general.button.label.cancel'));

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(cancelled).toHaveBeenCalledOnce();
    });

    it('should emit cancelled on cancel only when the discard is confirmed', async () => {
      const cancelled = vi.fn();
      fixture.componentInstance.cancelled.subscribe(cancelled);
      await type('name-en', 'Operators');

      await click(footerButton('general.button.label.cancel'));
      expect(cancelled).not.toHaveBeenCalled();
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();

      expect(cancelled).toHaveBeenCalledOnce();
    });

    it('should create the role with every translation and emit the created role', async () => {
      const saved = vi.fn();
      fixture.componentInstance.saved.subscribe(saved);
      await type('name-en', 'Operators');
      await type('name-it', 'Operatori');
      await type('description-en', 'Daily operations');
      await click(checkbox('USER_DELETION'));

      await click(footerButton('core.pages.role-detail.create'));

      expect(roleService.createRole).toHaveBeenCalledWith({
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
          { language: Language.It, name: 'Operatori', description: '' },
        ],
        permissions: ['USER_DELETION'],
      });
      expect(roleService.updateRole).not.toHaveBeenCalled();
      expect(saved).toHaveBeenCalledWith(savedRole);
    });

    it('should show the errors instead of creating an invalid form', async () => {
      await type('name-en', 'Operators');

      await click(footerButton('core.pages.role-detail.create'));

      expect(roleService.createRole).not.toHaveBeenCalled();
      expect(errors()).toEqual(['core.pages.role-detail.errors.required']);
    });
  });
});
