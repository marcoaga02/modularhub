import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { retry } from 'rxjs';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { ProgressSpinner } from 'primeng/progressspinner';
import { Tag } from 'primeng/tag';
import { RoleSummary } from 'app/core/api/generated';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import {
  countAssigned,
  countChanges,
  groupAssignableRoles,
} from 'app/modules/user-management/pages/user-roles-form/user-roles-form.utils';

export type UserRolesFormConfig = { user: UserResponse };

@Component({
  selector: 'app-user-roles-form',
  imports: [ReactiveFormsModule, TranslatePipe, Avatar, Button, Checkbox, ProgressSpinner, Tag],
  templateUrl: './user-roles-form.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class UserRolesFormComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly config = inject<DynamicDialogConfig<UserRolesFormConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly userService = inject(UserService);
  private readonly currentLang = injectCurrentLang();

  protected readonly user = this.config.data!.user;
  protected readonly countAssigned = countAssigned;
  private readonly initialRoleIds = this.user.roles.map((role) => role.id);

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly roles = signal<RoleSummary[]>([]);
  protected readonly rolesForm = this.formBuilder.nonNullable.group({
    roleIds: [this.initialRoleIds],
  });
  protected readonly selectedRoleIds = toSignal(this.rolesForm.controls.roleIds.valueChanges, {
    initialValue: this.initialRoleIds,
  });

  protected readonly fullName = getFullName(this.user.firstname, this.user.lastname);
  protected readonly initials = getInitials(this.user.firstname, this.user.lastname);
  protected readonly groups = computed(() =>
    groupAssignableRoles(this.roles(), this.currentLang()),
  );
  protected readonly changes = computed(() =>
    countChanges(this.initialRoleIds, this.selectedRoleIds()),
  );

  constructor() {
    this.userService
      .getAssignableRoles()
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: (roles) => {
          this.roles.set(roles);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  protected onCancelClick() {
    if (!this.changes()) {
      this.ref.close();
      return;
    }

    this.confirmDialog.confirmDiscardChanges(() => this.ref.close());
  }

  protected onSaveClick() {
    this.saving.set(true);
    this.userService
      .updateUserRoles(this.user.id, this.rolesForm.controls.roleIds.value)
      .subscribe({
        next: (user) => this.ref.close(user),
        error: () => this.saving.set(false),
      });
  }
}
