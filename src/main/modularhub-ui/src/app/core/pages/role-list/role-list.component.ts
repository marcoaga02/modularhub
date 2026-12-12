import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { RoleService } from 'app/core/api/services/role.service';
import { PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { Badge } from 'primeng/badge';
import { Button } from 'primeng/button';
import { PrimeTemplate, TreeNode } from 'primeng/api';
import { Tree } from 'primeng/tree';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { getRoleName, RoleItem } from 'app/core/utils/functions/role-name';
import { injectCurrentLang } from 'app/core/utils/functions/language';
import { forkJoin } from 'rxjs';
import { PermissionService } from 'app/core/api/services/permission.service';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

interface ScopeItem {
  namespace: string;
  icon: string;
  roleCount: number;
}

interface RoleNode extends TreeNode<RoleItem> {
  key: string;
  data: RoleItem;
}

interface ScopeNode extends TreeNode {
  key: string;
  data: ScopeItem;
  children: RoleNode[];
}

@Component({
  selector: 'app-role-list',
  imports: [
    TranslatePipe,
    Badge,
    Button,
    Tree,
    PrimeTemplate,
    TemplateItemDirective,
    RoleDetailComponent,
  ],
  templateUrl: './role-list.component.html',
  host: {
    class: 'flex h-full flex-col gap-6',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class RoleListComponent implements HasUnsavedChanges {
  private readonly roleService = inject(RoleService);
  private readonly permissionService = inject(PermissionService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly currentLang = injectCurrentLang();

  protected readonly loading = signal(true);
  protected readonly roles = signal<RoleResponse[]>([]);
  protected readonly catalog = signal<PermissionGroup[]>([]);
  protected readonly isEmpty = computed(() => !this.loading() && this.roles().length === 0);

  private readonly roleItems = computed(() => {
    const language = this.currentLang();

    return this.roles()
      .map((role): RoleItem => ({ ...role, label: getRoleName(role, language) }))
      .sort(
        (a, b) => Number(b.system) - Number(a.system) || a.label.localeCompare(b.label, language),
      );
  });

  private readonly collapsedScopes = signal<ReadonlySet<string>>(new Set());

  protected readonly roleTree = computed(() => {
    const roles = this.roleItems();
    const collapsed = this.collapsedScopes();

    return this.catalog()
      .map((group): ScopeNode => {
        const children = roles
          .filter((role) => role.namespace === group.namespace)
          .map(
            (role): RoleNode => ({
              key: role.id,
              type: 'role',
              label: role.label,
              leaf: true,
              data: role,
            }),
          );

        return {
          key: group.namespace,
          type: 'scope',
          selectable: false,
          expanded: !collapsed.has(group.namespace),
          data: { namespace: group.namespace, icon: group.icon, roleCount: children.length },
          children,
        };
      })
      .filter((scope) => scope.children.length > 0);
  });

  protected readonly roleNodes = computed(() => this.roleTree().flatMap((scope) => scope.children));

  protected readonly creating = signal(false);
  private readonly selectedRoleId = signal<string | null>(null);
  protected readonly selectedNode = computed(
    () => this.roleNodes().find((node) => node.key === this.selectedRoleId()) ?? null,
  );
  protected readonly selectedRole = computed(() => this.selectedNode()?.data ?? null);

  private readonly tree = viewChild(Tree);
  private readonly detail = viewChild(RoleDetailComponent);

  // TODO sistemare retry

  constructor() {
    this.loadData();
  }

  private loadData() {
    forkJoin({
      roles: this.roleService.getAllRoles(),
      catalog: this.permissionService.getPermissionCatalog(),
    }).subscribe({
      next: ({ roles, catalog }) => {
        this.roles.set(roles);
        this.catalog.set(catalog);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  hasUnsavedChanges(): boolean {
    return this.detail()?.hasChanges() ?? false;
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  protected onSelectionChange(selection: TreeNode | TreeNode[] | null | undefined) {
    if (!selection || Array.isArray(selection)) {
      this.restoreSelection();
      return;
    }

    this.confirmLeave(
      () => {
        this.creating.set(false);
        this.selectedRoleId.set(selection.key ?? null);
      },
      () => this.restoreSelection(),
    );
  }

  protected onScopeToggle(scope: TreeNode, collapsed: boolean) {
    this.collapsedScopes.update((scopes) => {
      const updated = new Set(scopes);
      if (collapsed) {
        updated.add(scope.key!);
      } else {
        updated.delete(scope.key!);
      }
      return updated;
    });
  }

  private restoreSelection() {
    this.tree()?.selection.set(this.selectedNode());
  }

  protected onRoleSaved(saved: RoleResponse) {
    this.roles.update((roles) =>
      roles.some((role) => role.id === saved.id)
        ? roles.map((role) => (role.id === saved.id ? saved : role))
        : [...roles, saved],
    );
    this.onScopeToggle({ key: saved.namespace }, false);
    this.creating.set(false);
    this.selectedRoleId.set(saved.id);
  }

  protected onAddClick() {
    if (this.creating()) {
      return;
    }

    this.confirmLeave(() => {
      this.selectedRoleId.set(null);
      this.creating.set(true);
    });
  }

  protected onCreateCancelled() {
    this.creating.set(false);
  }

  private confirmLeave(leave: () => void, stay?: () => void) {
    if (this.hasUnsavedChanges()) {
      this.confirmDialog.confirmDiscardChanges(leave, stay);
    } else {
      leave();
    }
  }
}
