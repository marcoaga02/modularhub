import { Component, computed, inject, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { RoleService } from 'app/core/api/services/role.service';
import { RoleResponse } from 'app/core/api/generated';
import { Badge } from 'primeng/badge';
import { Button } from 'primeng/button';
import { FormsModule } from '@angular/forms';
import { Tag } from 'primeng/tag';
import { Listbox } from 'primeng/listbox';
import { Avatar } from 'primeng/avatar';
import { getNameInitials } from 'app/core/utils/functions/text';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { ADMIN_ROLE_CODE } from 'app/core/utils/constants/roles';
import { getRoleName } from 'app/core/utils/functions/role-name';
import { injectCurrentLang } from 'app/core/utils/functions/language';

type RoleItem = RoleResponse & { label: string };

@Component({
  selector: 'app-role-list',
  imports: [TranslatePipe, Badge, Button, FormsModule, Tag, Listbox, Avatar, TemplateItemDirective],
  templateUrl: './role-list.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class RoleListComponent {
  private readonly roleService = inject(RoleService);
  private readonly currentLang = injectCurrentLang();

  protected readonly loading = signal(true);
  protected readonly roles = signal<RoleResponse[]>([]);
  protected readonly isEmpty = computed(() => !this.loading() && this.roles().length === 0);

  protected readonly roleItems = computed(() => {
    const language = this.currentLang();

    return this.roles()
      .map((role): RoleItem => ({ ...role, label: getRoleName(role, language) }))
      .sort(
        (a, b) => Number(b.system) - Number(a.system) || a.label.localeCompare(b.label, language),
      );
  });

  private readonly selectedRoleId = signal<string | null>(null);
  protected readonly selectedRole = computed(
    () => this.roleItems().find((role) => role.id === this.selectedRoleId()) ?? null,
  );

  protected readonly getNameInitials = getNameInitials;
  protected readonly adminRoleCode = ADMIN_ROLE_CODE;

  // TODO sistemare retry

  constructor() {
    this.loadRoles();
  }

  private loadRoles() {
    this.roleService.getAllRoles().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
      },
    });
  }

  protected onRoleSelect(role: RoleItem | null) {
    this.selectedRoleId.set(role?.id ?? null);
  }

  protected onAddClick() {
    // TODO implementare
  }
}
