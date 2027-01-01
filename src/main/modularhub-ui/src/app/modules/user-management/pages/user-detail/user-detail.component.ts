import { Component, computed, inject, input, output } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { TranslatePipe } from '@ngx-translate/core';
import { MenuItem } from 'primeng/api';
import { Button } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { Tag } from 'primeng/tag';
import { catchError, map, Observable, of, startWith, switchMap } from 'rxjs';
import { Audit } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { DetailRowComponent } from 'app/core/components/detail-row/detail-row.component';
import { PersonAvatarComponent } from 'app/core/components/person-avatar/person-avatar.component';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { getFullName } from 'app/core/utils/functions/person-name.utils';
import { LocalizedDatePipe } from 'app/core/utils/pipes/localized-date-pipe';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import {
  canManageUser,
  hasActions,
  menuActions,
  UserAction,
  UserActionRules,
} from 'app/modules/user-management/pages/user-detail/user-detail.utils';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';
import { toUserRoleItems } from 'app/modules/user-management/utils/functions/user-roles.utils';
import { PasswordResetService } from 'app/modules/user-management/utils/services/password-reset.service';

@Component({
  selector: 'app-user-detail',
  imports: [
    TranslatePipe,
    PersonAvatarComponent,
    Button,
    Menu,
    Tag,
    DetailRowComponent,
    SectionTitleComponent,
    LocalizedDatePipe,
  ],
  templateUrl: './user-detail.component.html',
  host: { class: 'flex min-h-0 flex-col' },
})
export class UserDetailComponent {
  private readonly userService = inject(UserService);
  private readonly accountService = inject(AccountService);
  private readonly passwordReset = inject(PasswordResetService);
  private readonly currentLang = injectCurrentLang();

  readonly user = input.required<UserResponse>();
  readonly edit = output<UserResponse>();
  readonly assignRoles = output<UserResponse>();
  readonly remove = output<UserResponse>();
  readonly dismiss = output<void>();

  protected readonly fullName = computed(() =>
    getFullName(this.user().firstname, this.user().lastname),
  );
  protected readonly roles = computed(() => toUserRoleItems(this.user().roles, this.currentLang()));
  private readonly rules = computed<UserActionRules>(() => ({
    canUpdate: this.isAllowed(UserManagementPermissions.USER_UPDATE),
    canResetPassword: this.isAllowed(UserManagementPermissions.USER_PASSWORD_RESET),
    canDelete: this.isAllowed(UserManagementPermissions.USER_DELETE),
    isOwnAccount: isCurrentAccount(this.user().username, this.accountService.account()),
  }));
  protected readonly canUpdate = computed(() => this.rules().canUpdate);
  protected readonly canAssignRoles = computed(() =>
    this.isAllowed(UserManagementPermissions.USER_ROLE_ASSIGNMENT),
  );
  protected readonly menuItems = computed<MenuItem[]>(() =>
    menuActions(this.rules()).flatMap((action, index) =>
      index ? [{ separator: true }, this.toMenuItem(action)] : [this.toMenuItem(action)],
    ),
  );
  protected readonly hasActions = computed(() => hasActions(this.rules()));
  protected readonly audit = toSignal(
    toObservable(this.user).pipe(switchMap((user) => this.loadAudit(user.id))),
    { initialValue: undefined },
  );

  private isAllowed(permission: string): boolean {
    return (
      this.accountService.hasPermission(permission) &&
      canManageUser(this.user(), this.accountService.account())
    );
  }

  private toMenuItem(action: UserAction): MenuItem {
    switch (action.kind) {
      case 'reset-password':
        return {
          label: 'modules.user-management.reset-password.label',
          icon: 'pi pi-refresh',
          command: () => this.passwordReset.resetPassword(this.user().id),
        };
      case 'delete':
        return {
          label: 'general.button.label.delete',
          icon: 'pi pi-trash',
          danger: true,
          disabled: action.disabled,
          command: () => this.remove.emit(this.user()),
        };
    }
  }

  private loadAudit(id: UUID): Observable<Audit | undefined> {
    return this.userService.getUserById(id).pipe(
      map((user) => user.audit),
      catchError(() => of<Audit | undefined>(undefined)),
      startWith<Audit | undefined>(undefined),
    );
  }
}
