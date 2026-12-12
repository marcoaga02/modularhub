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
    namespace: 'CORE',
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
    namespace: 'USER_MANAGEMENT',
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
    namespace: 'USER_MANAGEMENT',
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
    namespace: 'USER_MANAGEMENT',
    system: false,
    translations: [
      { language: Language.En, name: 'Auditor' },
      { language: Language.It, name: 'Revisore' },
    ],
    permissions: [],
    userCount: 0,
  };
  const roleEditor: RoleResponse = {
    id: 'role-editor-id' as UUID,
    namespace: 'CORE',
    system: false,
    translations: [
      { language: Language.En, name: 'Role editor' },
      { language: Language.It, name: 'Editor ruoli' },
    ],
    permissions: ['ROLE_MANAGEMENT'],
    userCount: 0,
  };

  const catalog: PermissionGroup[] = [
    { namespace: 'CORE', icon: 'pi pi-server', permissions: ['ROLE_MANAGEMENT'] },
    { namespace: 'USER_MANAGEMENT', icon: 'pi pi-user', permissions: ['USER_MANAGEMENT'] },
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

  function scopeNodes(): HTMLElement[] {
    return Array.from(element.querySelectorAll<HTMLElement>('li[role="treeitem"][aria-level="1"]'));
  }

  function roleNodes(): HTMLElement[] {
    return Array.from(element.querySelectorAll<HTMLElement>('li[role="treeitem"][aria-level="2"]'));
  }

  function nodeContent(node: HTMLElement): HTMLElement {
    return node.querySelector<HTMLElement>('.p-tree-node-content')!;
  }

  function scopeTexts(): string[][] {
    return scopeNodes().map((scope) => [
      nodeContent(scope).querySelector('.uppercase')!.textContent.trim(),
      nodeContent(scope).querySelector('p-badge')!.textContent.trim(),
    ]);
  }

  function roleNames(): string[] {
    return roleNodes().map((role) => role.querySelector('.font-medium')!.textContent.trim());
  }

  function userCount(role: HTMLElement): { text: string; title: string | null } {
    const count = role.querySelector('.pi-users')!.parentElement!;
    return { text: count.textContent.trim(), title: count.getAttribute('title') };
  }

  function selectedStates(): (string | null)[] {
    return roleNodes().map((role) => role.getAttribute('aria-selected'));
  }

  function detailPanel(): HTMLElement | null {
    return element.querySelector('app-role-detail');
  }

  function detail(): RoleDetailComponent {
    return fixture.debugElement.query(By.directive(RoleDetailComponent))
      .componentInstance as RoleDetailComponent;
  }

  async function clickNewRole() {
    element.querySelector<HTMLButtonElement>('p-button button')!.click();
    await fixture.whenStable();
  }

  async function select(node: HTMLElement) {
    nodeContent(node).click();
    await fixture.whenStable();
  }

  async function toggle(scope: HTMLElement) {
    scope.querySelector<HTMLButtonElement>('.p-tree-node-toggle-button')!.click();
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

    expect(element.querySelector('h1 + p-badge')?.textContent.trim()).toBe('3');
  });

  it('should show one node per role', async () => {
    await render(of([admin, userManager, projectManager]));

    expect(roleNodes()).toHaveLength(3);
  });

  it('should group the roles by scope in the catalog order', async () => {
    await render(of([projectManager, roleEditor, admin, userManager]));

    expect(scopeTexts()).toEqual([
      ['permissions.providers.CORE', '2'],
      ['permissions.providers.USER_MANAGEMENT', '2'],
    ]);
    expect(nodeContent(scopeNodes()[0]).querySelector('i')!.classList).toContain('pi-server');
    expect(nodeContent(scopeNodes()[1]).querySelector('i')!.classList).toContain('pi-user');
    expect(roleNames()).toEqual([
      'Administrator',
      'Role editor',
      'User manager',
      'Project manager',
    ]);
  });

  it('should hide the scopes without roles', async () => {
    await render(of([projectManager]));

    expect(scopeTexts()).toEqual([['permissions.providers.USER_MANAGEMENT', '1']]);
  });

  it('should hide the roles whose scope is not in the catalog', async () => {
    await render(of([admin, { ...projectManager, namespace: 'REMOVED' }]));

    expect(roleNames()).toEqual(['Administrator']);
  });

  it('should show the system roles first and then the others, each sorted by name', async () => {
    await render(of([projectManager, admin, auditor, userManager]));

    expect(roleNames()).toEqual(['Administrator', 'User manager', 'Auditor', 'Project manager']);
  });

  it('should show and sort the names in the current language', async () => {
    await render(of([projectManager, admin, auditor, userManager]));

    await useLanguage(Language.It);

    expect(roleNames()).toEqual(['Amministratore', 'Gestore utenti', 'Capo progetto', 'Revisore']);
  });

  it('should keep the selected role when the language changes', async () => {
    await render(of([admin, projectManager]));
    await select(roleNodes().at(-1)!);

    await useLanguage(Language.It);

    expect(selectedStates()).toEqual(['false', 'true']);
    expect(detailPanel()).not.toBeNull();
  });

  it('should show the lock only on system roles', async () => {
    await render(of([admin, roleEditor]));

    expect(roleNodes()[0].querySelector('.pi-lock')?.getAttribute('title')).toBe(
      'core.pages.role-list.system',
    );
    expect(roleNodes().at(-1)!.querySelector('.pi-lock')).toBeNull();
  });

  it('should show the user count of the role', async () => {
    await render(of([admin, userManager, projectManager]));

    expect(roleNodes().map(userCount)).toEqual([
      { text: '1', title: 'core.pages.role-list.users-count.one' },
      { text: '0', title: 'core.pages.role-list.users-count.other' },
      { text: '3', title: 'core.pages.role-list.users-count.other' },
    ]);
  });

  it('should not show the permission count of the role', async () => {
    await render(of([admin, projectManager]));

    expect(roleNodes().map((role) => role.querySelector('.pi-shield'))).toEqual([null, null]);
  });

  it('should show every scope expanded at first', async () => {
    await render(of([admin, projectManager]));

    expect(scopeNodes().map((scope) => scope.getAttribute('aria-expanded'))).toEqual([
      'true',
      'true',
    ]);
  });

  it('should hide the roles of a collapsed scope and show them again when expanded', async () => {
    await render(of([admin, roleEditor, projectManager]));

    await toggle(scopeNodes()[0]);
    expect(scopeNodes()[0].getAttribute('aria-expanded')).toBe('false');
    expect(roleNames()).toEqual(['Project manager']);

    await toggle(scopeNodes()[0]);
    expect(roleNames()).toEqual(['Administrator', 'Role editor', 'Project manager']);
  });

  it('should keep the collapsed scopes when the roles change', async () => {
    await render(of([admin, projectManager]));
    await select(roleNodes()[0]);
    await toggle(scopeNodes().at(-1)!);

    detail().saved.emit(admin);
    await fixture.whenStable();

    expect(scopeNodes().map((scope) => scope.getAttribute('aria-expanded'))).toEqual([
      'true',
      'false',
    ]);
  });

  it('should keep the detail open when the scope of the selected role is collapsed', async () => {
    await render(of([admin, projectManager]));
    await select(roleNodes()[0]);

    await toggle(scopeNodes()[0]);

    expect(detail().role()?.id).toBe(admin.id);
  });

  it('should not select anything when a scope is clicked', async () => {
    await render(of([admin]));

    await select(scopeNodes()[0]);

    expect(selectedStates()).toEqual(['false']);
    expect(detailPanel()).toBeNull();
  });

  it('should show the detail panel only after a role is selected', async () => {
    await render(of([admin, projectManager]));
    expect(detailPanel()).toBeNull();

    await select(roleNodes().at(-1)!);

    expect(selectedStates()).toEqual(['false', 'true']);
    expect(detailPanel()).not.toBeNull();
  });

  it('should keep the role selected when it is clicked again', async () => {
    await render(of([admin, projectManager]));
    await select(roleNodes().at(-1)!);

    await select(roleNodes().at(-1)!);

    expect(selectedStates()).toEqual(['false', 'true']);
    expect(detail().role()?.id).toBe(projectManager.id);
  });

  it('should pass the selected role and the permission catalog to the detail', async () => {
    await render(of([admin, projectManager]));

    await select(roleNodes().at(-1)!);

    expect(detail().role()).toEqual({ ...projectManager, label: 'Project manager' });
    expect(detail().catalog()).toEqual(catalog);
  });

  it('should replace the saved role and keep it selected', async () => {
    await render(of([admin, projectManager, auditor]));
    await select(roleNodes().at(-1)!);
    const saved: RoleResponse = {
      ...projectManager,
      translations: [
        { language: Language.En, name: 'Account manager' },
        { language: Language.It, name: 'Responsabile clienti' },
      ],
      permissions: [],
    };

    detail().saved.emit(saved);
    await fixture.whenStable();

    expect(roleNames()).toEqual(['Administrator', 'Account manager', 'Auditor']);
    expect(selectedStates()).toEqual(['false', 'true', 'false']);
    expect(detail().role()).toEqual({ ...saved, label: 'Account manager' });
  });

  it('should open an empty detail and clear the selection on new role', async () => {
    await render(of([admin, projectManager]));
    await select(roleNodes().at(-1)!);

    await clickNewRole();

    expect(detail().role()).toBeNull();
    expect(detail().catalog()).toEqual(catalog);
    expect(selectedStates()).toEqual(['false', 'false']);
  });

  it('should leave the new role when a role is selected', async () => {
    await render(of([admin, projectManager]));
    await clickNewRole();

    await select(roleNodes().at(-1)!);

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

    expect(roleNames()).toEqual(['Administrator', 'Auditor', 'Project manager']);
    expect(selectedStates()).toEqual(['false', 'true', 'false']);
    expect(element.querySelector('h1 + p-badge')?.textContent.trim()).toBe('3');
    expect(detail().role()).toEqual({ ...auditor, label: 'Auditor' });
  });

  it('should expand the collapsed scope of the created role', async () => {
    await render(of([admin, projectManager]));
    await toggle(scopeNodes().at(-1)!);
    await clickNewRole();

    detail().saved.emit(auditor);
    await fixture.whenStable();

    expect(scopeNodes().at(-1)!.getAttribute('aria-expanded')).toBe('true');
    expect(roleNames()).toEqual(['Administrator', 'Auditor', 'Project manager']);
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
      await select(roleNodes()[0]);

      await select(roleNodes()[1]);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(detail().role()?.id).toBe(projectManager.id);
    });

    it('should select another role when the discard is confirmed', async () => {
      await render(of([projectManager, auditor]));
      await select(roleNodes()[0]);
      await editName('Edited');

      await select(roleNodes()[1]);
      expect(detail().role()?.id).toBe(auditor.id);
      await resolveDiscard(true);

      expect(detail().role()?.id).toBe(projectManager.id);
      expect(selectedStates()).toEqual(['false', 'true']);
    });

    it('should keep the edited role selected when the discard is rejected', async () => {
      await render(of([projectManager, auditor]));
      await select(roleNodes()[0]);
      await editName('Edited');

      await select(roleNodes()[1]);
      await resolveDiscard(false);

      expect(detail().role()?.id).toBe(auditor.id);
      expect(selectedStates()).toEqual(['true', 'false']);
      expect(element.querySelector<HTMLInputElement>('#name-en')!.value).toBe('Edited');
    });

    it('should open the new role only when the discard is confirmed', async () => {
      await render(of([projectManager]));
      await select(roleNodes()[0]);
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

      await select(roleNodes()[0]);
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await editName('Edited');
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });

    it('should block the page unload only with unsaved changes', async () => {
      await render(of([projectManager]));
      await select(roleNodes()[0]);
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
    expect(element.querySelector('p-tree')).toBeNull();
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
    expect(element.querySelector('p-tree')).toBeNull();
  });
});
