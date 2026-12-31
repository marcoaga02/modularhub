import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Button } from 'primeng/button';
import { TreeNode } from 'primeng/api';
import { Tree } from 'primeng/tree';
import { RoleListComponent } from 'app/core/pages/role-list/role-list.component';
import { RoleService } from 'app/core/api/services/role.service';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { RoleListSkeletonComponent } from 'app/core/components/role-list-skeleton/role-list-skeleton.component';
import { PermissionService } from 'app/core/api/services/permission.service';
import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { UUID } from 'app/core/api/models/uuid';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';

describe('RoleListComponent', () => {
  const admin: RoleResponse = {
    id: 'admin-id' as UUID,
    namespace: 'CORE',
    admin: true,
    system: true,
    translations: [
      { language: Language.En, name: 'Administrator', description: 'Administrator description' },
      { language: Language.It, name: 'Amministratore', description: 'Amministratore description' },
    ],
    permissions: ['CORE:ROLE_MANAGEMENT', 'USER_MANAGEMENT:USER_READ'],
    userCount: 1,
  };
  const projectManager: RoleResponse = {
    id: 'project-manager-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    admin: false,
    system: false,
    translations: [
      {
        language: Language.En,
        name: 'Project manager',
        description: 'Project manager description',
      },
      { language: Language.It, name: 'Capo progetto', description: 'Capo progetto description' },
    ],
    permissions: ['USER_MANAGEMENT:USER_READ'],
    userCount: 3,
  };
  const auditor: RoleResponse = {
    id: 'auditor-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    admin: false,
    system: false,
    translations: [
      { language: Language.En, name: 'Auditor', description: 'Auditor description' },
      { language: Language.It, name: 'Revisore', description: 'Revisore description' },
    ],
    permissions: [],
    userCount: 0,
  };

  const catalog: PermissionGroup[] = [
    { namespace: 'CORE', icon: 'pi pi-server', permissions: ['CORE:ROLE_MANAGEMENT'] },
    {
      namespace: 'USER_MANAGEMENT',
      icon: 'pi pi-user',
      permissions: ['USER_MANAGEMENT:USER_READ'],
    },
  ];

  let fixture: ComponentFixture<RoleListComponent>;
  let roleService: { getAllRoles: ReturnType<typeof vi.fn> };
  let permissionService: { getPermissionCatalog: ReturnType<typeof vi.fn> };
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;

  async function render(
    roles: Observable<RoleResponse[]>,
    permissionCatalog: Observable<PermissionGroup[]> = of(catalog),
  ) {
    roleService = { getAllRoles: vi.fn().mockReturnValue(roles) };
    permissionService = { getPermissionCatalog: vi.fn().mockReturnValue(permissionCatalog) };
    confirmDialog = mockConfirmDialog();
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: RoleService, useValue: roleService },
        { provide: PermissionService, useValue: permissionService },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: NotificationService, useValue: { success: vi.fn() } },
      ],
    });
    fixture = TestBed.createComponent(RoleListComponent);
    await fixture.whenStable();
  }

  function tree(): Tree | undefined {
    return fixture.debugElement.query(By.directive(Tree))?.componentInstance as Tree | undefined;
  }

  function scopes(): TreeNode[] {
    return tree()!.value;
  }

  function roleNode(id: string): TreeNode {
    return scopes()
      .flatMap((scope) => scope.children!)
      .find((node) => node.key === id)!;
  }

  function selectedKey(): string | undefined {
    return (tree()!.selection() as TreeNode | null)?.key;
  }

  function detail(): RoleDetailComponent | undefined {
    return fixture.debugElement.query(By.directive(RoleDetailComponent))?.componentInstance as
      | RoleDetailComponent
      | undefined;
  }

  async function select(node: TreeNode | null) {
    tree()!.selection.set(node);
    await fixture.whenStable();
  }

  async function collapse(scope: TreeNode, collapsed: boolean) {
    const event = { originalEvent: new Event('click'), node: scope };
    (collapsed ? tree()!.onNodeCollapse : tree()!.onNodeExpand).emit(event);
    await fixture.whenStable();
  }

  async function clickButton(button: Button) {
    button.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  async function clickNewRole() {
    await clickButton(fixture.debugElement.query(By.directive(Button)).componentInstance);
  }

  function makeDetailDirty() {
    vi.spyOn(detail()!, 'hasChanges').mockReturnValue(true);
  }

  async function emitSaved(role: RoleResponse) {
    detail()!.saved.emit(role);
    await fixture.whenStable();
  }

  async function resolveDiscard(confirmed: boolean) {
    confirmDialog.confirmDiscardChanges.mock.lastCall![confirmed ? 0 : 1]?.();
    await fixture.whenStable();
  }

  function isSkeletonShown(): boolean {
    return fixture.debugElement.query(By.directive(RoleListSkeletonComponent)) !== null;
  }

  function loadError(): LoadErrorComponent | undefined {
    return fixture.debugElement.query(By.directive(LoadErrorComponent))?.componentInstance;
  }

  async function retry() {
    loadError()!.retry.emit();
    await fixture.whenStable();
  }

  it('should load the roles and the permission catalog once on creation', async () => {
    await render(of([admin]));

    expect(roleService.getAllRoles).toHaveBeenCalledOnce();
    expect(permissionService.getPermissionCatalog).toHaveBeenCalledOnce();
  });

  it('should show the skeleton instead of an empty tree until the roles arrive', async () => {
    const roles = new Subject<RoleResponse[]>();
    await render(roles);
    expect(isSkeletonShown()).toBe(true);
    expect(tree()).toBeUndefined();

    roles.next([admin]);
    roles.complete();
    await fixture.whenStable();

    expect(isSkeletonShown()).toBe(false);
    expect(tree()).toBeDefined();
  });

  it('should pass the roles grouped by scope to the tree', async () => {
    await render(of([projectManager, admin]));

    expect(scopes()).toEqual([
      expect.objectContaining({
        key: 'CORE',
        type: 'scope',
        selectable: false,
        expanded: true,
        data: {
          namespace: 'CORE',
          icon: 'pi pi-server',
          roles: [{ ...admin, label: 'Administrator' }],
        },
        children: [
          expect.objectContaining({
            key: admin.id,
            type: 'role',
            label: 'Administrator',
            leaf: true,
            data: { ...admin, label: 'Administrator' },
          }),
        ],
      }),
      expect.objectContaining({
        key: 'USER_MANAGEMENT',
        children: [expect.objectContaining({ key: projectManager.id })],
      }),
    ]);
  });

  it('should label the roles in the current language', async () => {
    await render(of([admin]));

    TestBed.inject(TranslateService).use(Language.It);
    await fixture.whenStable();

    expect(roleNode(admin.id).label).toBe('Amministratore');
  });

  describe('scopes', () => {
    it('should collapse and expand a scope', async () => {
      await render(of([admin, projectManager]));

      await collapse(scopes()[0], true);
      expect(scopes().map((scope) => scope.expanded)).toEqual([false, true]);

      await collapse(scopes()[0], false);
      expect(scopes().map((scope) => scope.expanded)).toEqual([true, true]);
    });

    it('should keep the collapsed scopes when the roles change', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(admin.id));
      await collapse(scopes()[1], true);

      await emitSaved(admin);

      expect(scopes().map((scope) => scope.expanded)).toEqual([true, false]);
    });

    it('should expand the collapsed scope of the saved role', async () => {
      await render(of([admin, projectManager]));
      await collapse(scopes()[1], true);
      await clickNewRole();

      await emitSaved(auditor);

      expect(scopes().map((scope) => scope.expanded)).toEqual([true, true]);
    });

    it('should keep the detail open when the scope of the selected role is collapsed', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(admin.id));

      await collapse(scopes()[0], true);

      expect(detail()!.role()?.id).toBe(admin.id);
    });
  });

  describe('selection', () => {
    it('should select the first role when the page opens', async () => {
      await render(of([projectManager, admin]));

      expect(selectedKey()).toBe(admin.id);
      expect(detail()!.role()?.id).toBe(admin.id);
    });

    it('should show the detail of the selected role', async () => {
      await render(of([admin, projectManager]));

      await select(roleNode(projectManager.id));

      expect(detail()!.role()).toEqual({ ...projectManager, label: 'Project manager' });
      expect(detail()!.catalog()).toEqual(catalog);
      expect(selectedKey()).toBe(projectManager.id);
    });

    it('should keep the role selected when it is clicked again', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(projectManager.id));

      await select(null);

      expect(selectedKey()).toBe(projectManager.id);
      expect(detail()!.role()?.id).toBe(projectManager.id);
    });

    it('should keep the selected role when the language changes', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(projectManager.id));

      TestBed.inject(TranslateService).use(Language.It);
      await fixture.whenStable();

      expect(selectedKey()).toBe(projectManager.id);
      expect(detail()!.role()?.label).toBe('Capo progetto');
    });

    it('should replace the saved role and keep it selected', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(projectManager.id));
      const saved: RoleResponse = {
        ...projectManager,
        translations: [
          {
            language: Language.En,
            name: 'Account manager',
            description: 'Account manager description',
          },
        ],
      };

      await emitSaved(saved);

      expect(roleNode(projectManager.id).label).toBe('Account manager');
      expect(selectedKey()).toBe(projectManager.id);
      expect(detail()!.role()).toEqual({ ...saved, label: 'Account manager' });
    });
  });

  describe('delete', () => {
    it('should remove the deleted role and select the first one', async () => {
      await render(of([admin, projectManager, auditor]));
      await select(roleNode(auditor.id));

      detail()!.deleted.emit({ ...auditor, label: 'Auditor' });
      await fixture.whenStable();

      expect(roleNode(auditor.id)).toBeUndefined();
      expect(selectedKey()).toBe(admin.id);
    });
  });

  describe('new role', () => {
    it('should open an empty detail and clear the selection', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(projectManager.id));

      await clickNewRole();

      expect(detail()!.role()).toBeNull();
      expect(detail()!.catalog()).toEqual(catalog);
      expect(selectedKey()).toBeUndefined();
    });

    it('should leave the new role when a role is selected', async () => {
      await render(of([admin, projectManager]));
      await clickNewRole();

      await select(roleNode(projectManager.id));

      expect(detail()!.role()?.id).toBe(projectManager.id);
    });

    it('should go back to the selected role on cancel', async () => {
      await render(of([admin, projectManager]));
      await select(roleNode(projectManager.id));
      await clickNewRole();

      detail()!.cancelled.emit();
      await fixture.whenStable();

      expect(selectedKey()).toBe(projectManager.id);
      expect(detail()!.role()?.id).toBe(projectManager.id);
    });

    it('should add the created role and select it', async () => {
      await render(of([admin, projectManager]));
      await clickNewRole();

      await emitSaved(auditor);

      expect(roleNode(auditor.id)).toBeDefined();
      expect(selectedKey()).toBe(auditor.id);
      expect(detail()!.role()).toEqual({ ...auditor, label: 'Auditor' });
    });
  });

  describe('unsaved changes', () => {
    it('should select another role without asking when the detail has no changes', async () => {
      await render(of([projectManager, auditor]));
      await select(roleNode(projectManager.id));

      await select(roleNode(auditor.id));

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(detail()!.role()?.id).toBe(auditor.id);
    });

    it('should select another role only when the discard is confirmed', async () => {
      await render(of([projectManager, auditor]));
      await select(roleNode(projectManager.id));
      makeDetailDirty();

      await select(roleNode(auditor.id));
      expect(detail()!.role()?.id).toBe(projectManager.id);
      await resolveDiscard(true);

      expect(detail()!.role()?.id).toBe(auditor.id);
      expect(selectedKey()).toBe(auditor.id);
    });

    it('should keep the edited role selected when the discard is rejected', async () => {
      await render(of([projectManager, auditor]));
      await select(roleNode(projectManager.id));
      const edited = detail();
      makeDetailDirty();

      await select(roleNode(auditor.id));
      await resolveDiscard(false);

      expect(detail()).toBe(edited);
      expect(detail()!.role()?.id).toBe(projectManager.id);
      expect(selectedKey()).toBe(projectManager.id);
    });

    it('should open the new role only when the discard is confirmed', async () => {
      await render(of([projectManager]));
      await select(roleNode(projectManager.id));
      makeDetailDirty();

      await clickNewRole();
      expect(detail()!.role()).not.toBeNull();
      await resolveDiscard(true);

      expect(detail()!.role()).toBeNull();
    });

    it('should keep the new role open when new role is clicked during creation', async () => {
      await render(of([projectManager]));
      await clickNewRole();
      const creating = detail();
      makeDetailDirty();

      await clickNewRole();

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(detail()).toBe(creating);
    });

    it('should report the unsaved changes of the detail', async () => {
      await render(of([projectManager]));
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await select(roleNode(projectManager.id));
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      makeDetailDirty();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });

    it('should block the page unload only with unsaved changes', async () => {
      await render(of([projectManager]));
      await select(roleNode(projectManager.id));
      const clean = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(clean);
      expect(clean.defaultPrevented).toBe(false);

      makeDetailDirty();
      const dirty = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(dirty);

      expect(dirty.defaultPrevented).toBe(true);
    });
  });

  describe('load error', () => {
    const unavailable = throwError(() => new Error('unavailable'));

    it('should load the roles again on retry when they cannot be loaded', async () => {
      await render(unavailable);
      roleService.getAllRoles.mockReturnValue(of([admin]));

      await retry();

      expect(loadError()).toBeUndefined();
      expect(roleNode(admin.id)).toBeDefined();
    });

    it('should load the permission catalog again on retry when it cannot be loaded', async () => {
      await render(of([admin]), unavailable);
      permissionService.getPermissionCatalog.mockReturnValue(of(catalog));

      await retry();

      expect(loadError()).toBeUndefined();
      expect(detail()!.catalog()).toEqual(catalog);
    });
  });
});
