import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PrimeTemplate } from 'primeng/api';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { Tree } from 'primeng/tree';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { RoleListSkeletonComponent } from 'app/core/components/role-list-skeleton/role-list-skeleton.component';
import { injectRoleSelection, RoleNode } from 'app/core/components/role-selection/role-selection';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { upsertById } from 'app/core/utils/functions/collection.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { toRoleItems } from 'app/core/utils/functions/role-name.utils';
import { ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { ProjectRoleDetailComponent } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.component';
import { ProjectRoleItem } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.utils';

function toRoleNode(role: ProjectRoleItem): RoleNode<ProjectRoleItem> {
  return { key: role.id, type: 'role', label: role.label, leaf: true, data: role };
}

@Component({
  selector: 'app-project-role-list',
  imports: [
    TranslatePipe,
    Button,
    PrimeTemplate,
    Tooltip,
    Tree,
    TemplateItemDirective,
    ItemCountComponent,
    LoadErrorComponent,
    RoleListSkeletonComponent,
    ProjectRoleDetailComponent,
  ],
  templateUrl: './project-role-list.component.html',
  host: {
    class: 'flex h-full flex-col gap-6',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class ProjectRoleListComponent implements HasUnsavedChanges {
  private readonly projectRoleService = inject(ProjectRoleService);
  private readonly currentLang = injectCurrentLang();

  private readonly tree = viewChild(Tree);
  private readonly detail = viewChild(ProjectRoleDetailComponent);

  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly roles = signal<ProjectRoleResponse[]>([]);

  protected readonly roleNodes = computed(() =>
    toRoleItems(this.roles(), this.currentLang()).map(toRoleNode),
  );
  protected readonly selection = injectRoleSelection({
    nodes: this.roleNodes,
    tree: this.tree,
    hasUnsavedChanges: () => this.hasUnsavedChanges(),
  });

  constructor() {
    this.loadRoles();
  }

  hasUnsavedChanges(): boolean {
    return this.detail()?.hasChanges() ?? false;
  }

  protected loadRoles() {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.projectRoleService.getRoles().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.loadFailed.set(true);
      },
    });
  }

  protected onRoleSaved(saved: ProjectRoleResponse) {
    this.roles.update((roles) => upsertById(roles, saved));
    this.selection.select(saved.id);
  }

  protected onRoleDeleted(deleted: ProjectRoleItem) {
    this.roles.update((roles) => roles.filter((role) => role.id !== deleted.id));
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }
}
