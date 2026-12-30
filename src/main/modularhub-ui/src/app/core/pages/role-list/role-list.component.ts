import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PrimeTemplate, TreeNode } from 'primeng/api';
import { Badge } from 'primeng/badge';
import { Button } from 'primeng/button';
import { Tree } from 'primeng/tree';
import { forkJoin } from 'rxjs';
import { PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { PermissionService } from 'app/core/api/services/permission.service';
import { RoleService } from 'app/core/api/services/role.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { groupRolesByScope, RoleGroup } from 'app/core/pages/role-list/role-list.utils';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { upsertById } from 'app/core/utils/functions/collection.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { RoleItem } from 'app/core/utils/functions/role-name.utils';
import { withValue } from 'app/core/utils/functions/set.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

interface RoleNode extends TreeNode<RoleItem> {
  key: string;
  data: RoleItem;
}

interface ScopeNode extends TreeNode {
  key: string;
  data: RoleGroup;
  children: RoleNode[];
}

function toScopeNode(group: RoleGroup, expanded: boolean): ScopeNode {
  return {
    key: group.namespace,
    type: 'scope',
    selectable: false,
    expanded,
    data: group,
    children: group.roles.map((role) => ({
      key: role.id,
      type: 'role',
      label: role.label,
      leaf: true,
      data: role,
    })),
  };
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
    ItemCountComponent,
    RoleDetailComponent,
    EmptyStateComponent,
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

  private readonly tree = viewChild(Tree);
  private readonly detail = viewChild(RoleDetailComponent);

  protected readonly loading = signal(true);
  protected readonly roles = signal<RoleResponse[]>([]);
  protected readonly catalog = signal<PermissionGroup[]>([]);
  private readonly collapsedScopes = signal<ReadonlySet<string>>(new Set());
  protected readonly creating = signal(false);
  private readonly selectedRoleId = signal<UUID | null>(null);

  protected readonly isEmpty = computed(() => !this.loading() && this.roles().length === 0);
  private readonly roleGroups = computed(() =>
    groupRolesByScope(this.catalog(), this.roles(), this.currentLang()),
  );
  protected readonly roleTree = computed(() => {
    const collapsed = this.collapsedScopes();
    return this.roleGroups().map((group) => toScopeNode(group, !collapsed.has(group.namespace)));
  });
  protected readonly roleNodes = computed(() => this.roleTree().flatMap((scope) => scope.children));
  private readonly selectedNode = computed(
    () =>
      this.roleNodes().find((node) => node.data.id === this.selectedRoleId()) ??
      this.roleNodes().at(0) ??
      null,
  );
  protected readonly treeSelection = computed(() => (this.creating() ? null : this.selectedNode()));
  protected readonly selectedRole = computed(() => this.selectedNode()?.data ?? null);

  constructor() {
    this.loadData();
  }

  hasUnsavedChanges(): boolean {
    return this.detail()?.hasChanges() ?? false;
  }

  protected onAddClick() {
    if (this.creating()) {
      return;
    }

    this.confirmLeave(() => this.creating.set(true));
  }

  protected onSelectionChange(selection: TreeNode | TreeNode[] | null | undefined) {
    if (!selection || Array.isArray(selection)) {
      this.restoreSelection();
      return;
    }

    const role: RoleItem = selection.data;
    this.confirmLeave(
      () => {
        this.creating.set(false);
        this.selectedRoleId.set(role.id);
      },
      () => this.restoreSelection(),
    );
  }

  protected onScopeToggle(scope: TreeNode, collapsed: boolean) {
    this.setScopeCollapsed(scope.key!, collapsed);
  }

  protected onRoleSaved(saved: RoleResponse) {
    this.roles.update((roles) => upsertById(roles, saved));
    this.setScopeCollapsed(saved.namespace, false);
    this.creating.set(false);
    this.selectedRoleId.set(saved.id);
  }

  protected onRoleDeleted(deleted: RoleItem) {
    this.roles.update((roles) => roles.filter((role) => role.id !== deleted.id));
  }

  protected onCreateCancelled() {
    this.creating.set(false);
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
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

  private setScopeCollapsed(namespace: string, collapsed: boolean) {
    this.collapsedScopes.update((scopes) => withValue(scopes, namespace, collapsed));
  }

  private restoreSelection() {
    this.tree()?.selection.set(this.treeSelection());
  }

  private confirmLeave(leave: () => void, stay?: () => void) {
    if (this.hasUnsavedChanges()) {
      this.confirmDialog.confirmDiscardChanges(leave, stay);
    } else {
      leave();
    }
  }
}
