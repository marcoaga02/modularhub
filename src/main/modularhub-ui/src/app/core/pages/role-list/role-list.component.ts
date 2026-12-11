import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { RoleService } from 'app/core/api/services/role.service';
import { PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { Badge } from 'primeng/badge';
import { Button } from 'primeng/button';
import { FormsModule } from '@angular/forms';
import { Tag } from 'primeng/tag';
import { Listbox } from 'primeng/listbox';
import { Avatar } from 'primeng/avatar';
import { getNameInitials } from 'app/core/utils/functions/text';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { ADMIN_ROLE_CODE } from 'app/core/utils/constants/roles';
import { getRoleName, RoleItem } from 'app/core/utils/functions/role-name';
import { injectCurrentLang } from 'app/core/utils/functions/language';
import { forkJoin } from 'rxjs';
import { PermissionService } from 'app/core/api/services/permission.service';
import { RoleDetailComponent } from 'app/core/pages/role-detail/role-detail.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

@Component({
  selector: 'app-role-list',
  imports: [
    TranslatePipe,
    Badge,
    Button,
    FormsModule,
    Tag,
    Listbox,
    Avatar,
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

  protected readonly roleItems = computed(() => {
    const language = this.currentLang();

    return this.roles()
      .map((role): RoleItem => ({ ...role, label: getRoleName(role, language) }))
      .sort(
        (a, b) => Number(b.system) - Number(a.system) || a.label.localeCompare(b.label, language),
      );
  });

  protected readonly creating = signal(false);
  private readonly selectedRoleId = signal<string | null>(null);
  protected readonly selectedRole = computed(
    () => this.roleItems().find((role) => role.id === this.selectedRoleId()) ?? null,
  );

  private readonly listbox = viewChild(Listbox);
  private readonly detail = viewChild(RoleDetailComponent);

  protected readonly getNameInitials = getNameInitials;
  protected readonly adminRoleCode = ADMIN_ROLE_CODE;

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

  protected onRoleSelect(role: RoleItem | null) {
    this.confirmLeave(
      () => {
        this.creating.set(false);
        this.selectedRoleId.set(role?.id ?? null);
      },
      () => this.listbox()?.writeValue(this.selectedRole()),
    );
  }

  protected onRoleSaved(saved: RoleResponse) {
    this.roles.update((roles) =>
      roles.some((role) => role.id === saved.id)
        ? roles.map((role) => (role.id === saved.id ? saved : role))
        : [...roles, saved],
    );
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
