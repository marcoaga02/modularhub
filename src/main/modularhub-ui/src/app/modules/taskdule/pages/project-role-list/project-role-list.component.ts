import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PrimeTemplate, TreeNode } from 'primeng/api';
import { Button } from 'primeng/button';
import { ProgressSpinner } from 'primeng/progressspinner';
import { Tooltip } from 'primeng/tooltip';
import { Tree } from 'primeng/tree';
import { retry } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { upsertById } from 'app/core/utils/functions/collection.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { toRoleItems } from 'app/core/utils/functions/role-name.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { ProjectRoleDetailComponent } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.component';
import { ProjectRoleItem } from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.utils';

interface RoleNode extends TreeNode<ProjectRoleItem> {
  key: string;
  data: ProjectRoleItem;
}

function toRoleNode(role: ProjectRoleItem): RoleNode {
  return { key: role.id, type: 'role', label: role.label, leaf: true, data: role };
}

@Component({
  selector: 'app-project-role-list',
  imports: [
    TranslatePipe,
    Button,
    PrimeTemplate,
    ProgressSpinner,
    Tooltip,
    Tree,
    TemplateItemDirective,
    ItemCountComponent,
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
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly currentLang = injectCurrentLang();

  private readonly tree = viewChild(Tree);
  private readonly detail = viewChild(ProjectRoleDetailComponent);

  protected readonly loading = signal(true);
  protected readonly roles = signal<ProjectRoleResponse[]>([]);
  protected readonly creating = signal(false);
  private readonly selectedRoleId = signal<UUID | null>(null);

  protected readonly roleNodes = computed(() =>
    toRoleItems(this.roles(), this.currentLang()).map(toRoleNode),
  );
  private readonly selectedNode = computed(
    () =>
      this.roleNodes().find((node) => node.data.id === this.selectedRoleId()) ??
      this.roleNodes().at(0) ??
      null,
  );
  protected readonly treeSelection = computed(() => (this.creating() ? null : this.selectedNode()));
  protected readonly selectedRole = computed(() => this.selectedNode()?.data ?? null);

  constructor() {
    this.projectRoleService
      .getRoles()
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: (roles) => {
          this.roles.set(roles);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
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

    const role: ProjectRoleItem = selection.data;
    this.confirmLeave(
      () => {
        this.creating.set(false);
        this.selectedRoleId.set(role.id);
      },
      () => this.restoreSelection(),
    );
  }

  protected onRoleSaved(saved: ProjectRoleResponse) {
    this.roles.update((roles) => upsertById(roles, saved));
    this.creating.set(false);
    this.selectedRoleId.set(saved.id);
  }

  protected onRoleDeleted(deleted: ProjectRoleItem) {
    this.roles.update((roles) => roles.filter((role) => role.id !== deleted.id));
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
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
