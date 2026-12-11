import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { RoleListComponent } from 'app/core/pages/role-list/role-list.component';
import { RoleService } from 'app/core/api/services/role.service';
import { PermissionService } from 'app/core/api/services/permission.service';
import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { UUID } from 'app/core/api/models/uuid';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

describe('RoleListComponent', () => {
  const admin: RoleResponse = {
    id: 'admin-id' as UUID,
    code: 'ADMIN',
    system: true,
    translations: [
      { language: Language.En, name: 'Administrator' },
      { language: Language.It, name: 'Amministratore' },
    ],
    permissions: ['ROLE_MANAGEMENT', 'USER_MANAGEMENT'],
    userCount: 1,
  };
  const userManager: RoleResponse = {
    id: 'user-manager-id' as UUID,
    code: 'USER_MANAGEMENT',
    system: true,
    translations: [
      { language: Language.En, name: 'User manager' },
      { language: Language.It, name: 'Gestore utenti' },
    ],
    permissions: ['USER_MANAGEMENT'],
    userCount: 0,
  };
  const projectManager: RoleResponse = {
    id: 'project-manager-id' as UUID,
    system: false,
    translations: [
      { language: Language.En, name: 'Project manager' },
      { language: Language.It, name: 'Capo progetto' },
    ],
    permissions: ['ROLE_MANAGEMENT', 'USER_MANAGEMENT'],
    userCount: 3,
  };
  const auditor: RoleResponse = {
    id: 'auditor-id' as UUID,
    system: false,
    translations: [
      { language: Language.En, name: 'Auditor' },
      { language: Language.It, name: 'Revisore' },
    ],
    permissions: [],
    userCount: 0,
  };

  const catalog: PermissionGroup[] = [
    { namespace: 'CORE', permissions: ['ROLE_MANAGEMENT'] },
    { namespace: 'USER_MANAGEMENT', permissions: ['USER_MANAGEMENT'] },
  ];

  let fixture: ComponentFixture<RoleListComponent>;
  let element: HTMLElement;
  let roleService: { getAllRoles: ReturnType<typeof vi.fn> };
  let permissionService: { getPermissionCatalog: ReturnType<typeof vi.fn> };
  let confirmDialog: { confirmDiscardChanges: ReturnType<typeof vi.fn> };

  async function render(
    roles: Observable<RoleResponse[]>,
    permissionCatalog: Observable<PermissionGroup[]> = of(catalog),
  ) {
    roleService = { getAllRoles: vi.fn().mockReturnValue(roles) };
    permissionService = { getPermissionCatalog: vi.fn().mockReturnValue(permissionCatalog) };
    confirmDialog = { confirmDiscardChanges: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: RoleService, useValue: roleService },
        { provide: PermissionService, useValue: permissionService },
        { provide: ConfirmDialogService, useValue: confirmDialog },
      ],
    });
    fixture = TestBed.createComponent(RoleListComponent);
    element = fixture.nativeElement;
    await fixture.whenStable();
  }

  function options(): HTMLElement[] {
    return Array.from(element.querySelectorAll<HTMLElement>('[role="option"]'));
  }

  function detailPanel(): HTMLElement | null {
    return element.querySelector('app-role-detail');
  }

  function optionTexts(option: HTMLElement): string[] {
    return Array.from(option.querySelectorAll('span')).map((span) => span.textContent.trim());
  }

  function optionLines(option: HTMLElement): string[] {
    return Array.from(option.querySelectorAll('.flex-col > span')).map((span) =>
      span.textContent.trim(),
    );
  }

  function optionNames(): string[] {
    return options().map((option) => optionLines(option)[0]);
  }

  function detail(): RoleDetailComponent {
    return fixture.debugElement.query(By.directive(RoleDetailComponent))
      .componentInstance as RoleDetailComponent;
  }

  async function clickNewRole() {
    element.querySelector<HTMLButtonElement>('p-button button')!.click();
    await fixture.whenStable();
  }

  async function select(option: HTMLElement) {
    option.click();
    await fixture.whenStable();
  }

  async function editName(value: string) {
    const input = element.querySelector<HTMLInputElement>('#name-en')!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function resolveDiscard(confirmed: boolean) {
    confirmDialog.confirmDiscardChanges.mock.lastCall![confirmed ? 0 : 1]?.();
    await fixture.whenStable();
  }

  function selectedStates(): (string | null)[] {
    return options().map((option) => option.getAttribute('aria-selected'));
  }

  async function useLanguage(language: Language) {
    TestBed.inject(TranslateService).use(language);
    await fixture.whenStable();
  }

  it('should show the page title', async () => {
    await render(of([]));

    expect(element.querySelector('h1')?.textContent.trim()).toBe('core.pages.role-list.title');
  });

  it('should load the roles and the permission catalog once on creation', async () => {
    await render(of([admin]));

    expect(roleService.getAllRoles).toHaveBeenCalledOnce();
    expect(permissionService.getPermissionCatalog).toHaveBeenCalledOnce();
  });

  it('should show the number of roles in the badge', async () => {
    await render(of([admin, userManager, projectManager]));

    expect(element.querySelector('p-badge')?.textContent.trim()).toBe('3');
  });

  it('should show one option per role', async () => {
    await render(of([admin, userManager, projectManager]));

    expect(options()).toHaveLength(3);
  });

  it('should show the system roles first and then the others, each sorted by name', async () => {
    await render(of([projectManager, admin, auditor, userManager]));

    expect(optionNames()).toEqual(['Administrator', 'User manager', 'Auditor', 'Project manager']);
  });

  it('should show and sort the names in the current language', async () => {
    await render(of([projectManager, admin, auditor, userManager]));

    await useLanguage(Language.It);

    expect(optionNames()).toEqual([
      'Amministratore',
      'Gestore utenti',
      'Capo progetto',
      'Revisore',
    ]);
  });

  it('should keep the selected role when the language changes', async () => {
    await render(of([admin, projectManager]));
    options().at(-1)!.click();
    await fixture.whenStable();

    await useLanguage(Language.It);

    expect(options().at(-1)!.getAttribute('aria-selected')).toBe('true');
    expect(detailPanel()).not.toBeNull();
  });

  it('should show the singular user count when the role has one user', async () => {
    await render(of([admin]));

    expect(optionLines(options()[0])[1]).toContain('core.pages.role-list.users-count.one');
  });

  it('should show the plural user count when the role has no users or more users', async () => {
    await render(of([userManager, projectManager]));

    expect(optionLines(options()[0])[1]).toContain('core.pages.role-list.users-count.other');
    expect(optionLines(options().at(-1)!)[1]).toContain('core.pages.role-list.users-count.other');
  });

  it('should show all permissions for the admin role', async () => {
    await render(of([admin]));

    expect(optionLines(options()[0])[1]).toContain('core.pages.role-list.all-permissions');
  });

  it('should show the singular permission count when the role has one permission', async () => {
    await render(of([userManager]));

    expect(optionLines(options()[0])[1]).toContain('core.pages.role-list.permissions-count.one');
  });

  it('should show the plural permission count when the role has more permissions', async () => {
    await render(of([projectManager]));

    expect(optionLines(options()[0])[1]).toContain('core.pages.role-list.permissions-count.other');
  });

  it('should show the system tag only on system roles', async () => {
    await render(of([admin, projectManager]));

    expect(options()[0].querySelector('p-tag')).not.toBeNull();
    expect(options().at(-1)!.querySelector('p-tag')).toBeNull();
  });

  it('should show the initials of the displayed name in the avatar', async () => {
    await render(of([projectManager]));

    expect(options()[0].querySelector('p-avatar')?.textContent.trim()).toBe('PM');
  });

  it('should show the detail panel only after a role is selected', async () => {
    await render(of([admin, projectManager]));
    expect(detailPanel()).toBeNull();

    options().at(-1)!.click();
    await fixture.whenStable();

    expect(options().at(-1)!.getAttribute('aria-selected')).toBe('true');
    expect(detailPanel()).not.toBeNull();
  });

  it('should pass the selected role and the permission catalog to the detail', async () => {
    await render(of([admin, projectManager]));

    options().at(-1)!.click();
    await fixture.whenStable();

    const detail = fixture.debugElement.query(By.directive(RoleDetailComponent))
      .componentInstance as RoleDetailComponent;
    expect(detail.role()).toEqual({ ...projectManager, label: 'Project manager' });
    expect(detail.catalog()).toEqual(catalog);
  });

  it('should replace the saved role and keep it selected', async () => {
    await render(of([admin, projectManager, auditor]));
    options().at(-1)!.click();
    await fixture.whenStable();
    const detail = fixture.debugElement.query(By.directive(RoleDetailComponent))
      .componentInstance as RoleDetailComponent;
    const saved: RoleResponse = {
      ...projectManager,
      translations: [
        { language: Language.En, name: 'Account manager' },
        { language: Language.It, name: 'Responsabile clienti' },
      ],
      permissions: [],
    };

    detail.saved.emit(saved);
    await fixture.whenStable();

    expect(optionNames()).toEqual(['Administrator', 'Account manager', 'Auditor']);
    expect(options()[1].getAttribute('aria-selected')).toBe('true');
    expect(detail.role()).toEqual({ ...saved, label: 'Account manager' });
  });

  it('should open an empty detail and clear the selection on new role', async () => {
    await render(of([admin, projectManager]));
    options().at(-1)!.click();
    await fixture.whenStable();

    await clickNewRole();

    expect(detail().role()).toBeNull();
    expect(detail().catalog()).toEqual(catalog);
    expect(options().map((option) => option.getAttribute('aria-selected'))).toEqual([
      'false',
      'false',
    ]);
  });

  it('should leave the new role when a role is selected', async () => {
    await render(of([admin, projectManager]));
    await clickNewRole();

    options().at(-1)!.click();
    await fixture.whenStable();

    expect(detail().role()).toEqual({ ...projectManager, label: 'Project manager' });
  });

  it('should close the new role on cancel', async () => {
    await render(of([admin, projectManager]));
    await clickNewRole();

    detail().cancelled.emit();
    await fixture.whenStable();

    expect(detailPanel()).toBeNull();
  });

  it('should add the created role and select it', async () => {
    await render(of([admin, projectManager]));
    await clickNewRole();

    detail().saved.emit(auditor);
    await fixture.whenStable();

    expect(optionNames()).toEqual(['Administrator', 'Auditor', 'Project manager']);
    expect(options()[1].getAttribute('aria-selected')).toBe('true');
    expect(element.querySelector('p-badge')?.textContent.trim()).toBe('3');
    expect(detail().role()).toEqual({ ...auditor, label: 'Auditor' });
  });

  it('should open the new role from the empty state', async () => {
    await render(of([]));

    element.querySelector<HTMLButtonElement>('.text-center p-button button')!.click();
    await fixture.whenStable();

    expect(element.textContent).not.toContain('core.pages.role-list.empty.title');
    expect(detail().role()).toBeNull();
  });

  describe('unsaved changes', () => {
    it('should select another role without asking when the detail has no changes', async () => {
      await render(of([projectManager, auditor]));
      await select(options()[0]);

      await select(options()[1]);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(detail().role()?.id).toBe(projectManager.id);
    });

    it('should select another role when the discard is confirmed', async () => {
      await render(of([projectManager, auditor]));
      await select(options()[0]);
      await editName('Edited');

      await select(options()[1]);
      expect(detail().role()?.id).toBe(auditor.id);
      await resolveDiscard(true);

      expect(detail().role()?.id).toBe(projectManager.id);
      expect(selectedStates()).toEqual(['false', 'true']);
    });

    it('should keep the edited role selected when the discard is rejected', async () => {
      await render(of([projectManager, auditor]));
      await select(options()[0]);
      await editName('Edited');

      await select(options()[1]);
      await resolveDiscard(false);

      expect(detail().role()?.id).toBe(auditor.id);
      expect(selectedStates()).toEqual(['true', 'false']);
      expect(element.querySelector<HTMLInputElement>('#name-en')!.value).toBe('Edited');
    });

    it('should open the new role only when the discard is confirmed', async () => {
      await render(of([projectManager]));
      await select(options()[0]);
      await editName('Edited');

      await clickNewRole();
      expect(detail().role()).not.toBeNull();
      await resolveDiscard(true);

      expect(detail().role()).toBeNull();
    });

    it('should keep the typed values when new role is clicked during creation', async () => {
      await render(of([projectManager]));
      await clickNewRole();
      await editName('Operators');

      await clickNewRole();

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(element.querySelector<HTMLInputElement>('#name-en')!.value).toBe('Operators');
    });

    it('should report the unsaved changes of the detail', async () => {
      await render(of([projectManager]));
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await select(options()[0]);
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await editName('Edited');
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });

    it('should block the page unload only with unsaved changes', async () => {
      await render(of([projectManager]));
      await select(options()[0]);
      const clean = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(clean);
      expect(clean.defaultPrevented).toBe(false);

      await editName('Edited');
      const dirty = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(dirty);

      expect(dirty.defaultPrevented).toBe(true);
    });
  });

  it('should show the empty state when there are no roles', async () => {
    await render(of([]));

    expect(element.textContent).toContain('core.pages.role-list.empty.title');
    expect(element.querySelector('p-listbox')).toBeNull();
  });

  it('should show the empty state when loading the roles fails', async () => {
    await render(throwError(() => new Error('boom')));

    expect(element.textContent).toContain('core.pages.role-list.empty.title');
  });

  it('should show the empty state when loading the permission catalog fails', async () => {
    await render(
      of([admin]),
      throwError(() => new Error('boom')),
    );

    expect(element.textContent).toContain('core.pages.role-list.empty.title');
    expect(element.querySelector('p-listbox')).toBeNull();
  });
});
