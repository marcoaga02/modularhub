import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PrimeTemplate, TreeNode } from 'primeng/api';
import { Badge } from 'primeng/badge';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { Tree } from 'primeng/tree';
import { forkJoin } from 'rxjs';
import { PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { PermissionService } from 'app/core/api/services/permission.service';
import { RoleService } from 'app/core/api/services/role.service';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { RoleListSkeletonComponent } from 'app/core/components/role-list-skeleton/role-list-skeleton.component';
import { injectRoleSelection, RoleNode } from 'app/core/components/role-selection/role-selection';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { groupRolesByScope, RoleGroup } from 'app/core/pages/role-list/role-list.utils';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { upsertById } from 'app/core/utils/functions/collection.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { RoleItem } from 'app/core/utils/functions/role-name.utils';
import { withValue } from 'app/core/utils/functions/set.utils';

interface ScopeNode extends TreeNode {
  key: string;
  data: RoleGroup;
  children: RoleNode<RoleItem>[];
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
    Tooltip,
    Tree,
    PrimeTemplate,
    TemplateItemDirective,
    ItemCountComponent,
    LoadErrorComponent,
    RoleListSkeletonComponent,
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
  private readonly currentLang = injectCurrentLang();

  private readonly tree = viewChild(Tree);
  private readonly detail = viewChild(RoleDetailComponent);

  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly roles = signal<RoleResponse[]>([]);
  protected readonly catalog = signal<PermissionGroup[]>([]);
  private readonly collapsedScopes = signal<ReadonlySet<string>>(new Set());

  private readonly roleGroups = computed(() =>
    groupRolesByScope(this.catalog(), this.roles(), this.currentLang()),
  );
  protected readonly roleTree = computed(() => {
    const collapsed = this.collapsedScopes();
    return this.roleGroups().map((group) => toScopeNode(group, !collapsed.has(group.namespace)));
  });
  protected readonly roleNodes = computed(() => this.roleTree().flatMap((scope) => scope.children));
  protected readonly selection = injectRoleSelection({
    nodes: this.roleNodes,
    tree: this.tree,
    hasUnsavedChanges: () => this.hasUnsavedChanges(),
  });

  constructor() {
    this.loadData();
  }

  hasUnsavedChanges(): boolean {
    return this.detail()?.hasChanges() ?? false;
  }

  protected loadData() {
    this.loading.set(true);
    this.loadFailed.set(false);
    forkJoin({
      roles: this.roleService.getAllRoles(),
      catalog: this.permissionService.getPermissionCatalog(),
    }).subscribe({
      next: ({ roles, catalog }) => {
        this.roles.set(roles);
        this.catalog.set(catalog);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.loadFailed.set(true);
      },
    });
  }

  protected onScopeToggle(scope: TreeNode, collapsed: boolean) {
    this.setScopeCollapsed(scope.key!, collapsed);
  }

  protected onRoleSaved(saved: RoleResponse) {
    this.roles.update((roles) => upsertById(roles, saved));
    this.setScopeCollapsed(saved.namespace, false);
    this.selection.select(saved.id);
  }

  protected onRoleDeleted(deleted: RoleItem) {
    this.roles.update((roles) => roles.filter((role) => role.id !== deleted.id));
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  private setScopeCollapsed(namespace: string, collapsed: boolean) {
    this.collapsedScopes.update((scopes) => withValue(scopes, namespace, collapsed));
  }
}
