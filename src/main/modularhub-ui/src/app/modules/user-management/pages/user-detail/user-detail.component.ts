import { Component, computed, inject, input, output } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, Observable, of, retry, startWith, switchMap } from 'rxjs';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Tag } from 'primeng/tag';
import { Button } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { MenuItem } from 'primeng/api';
import { Audit } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { DetailRowComponent } from 'app/core/components/detail-row/detail-row.component';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { LocalizedDatePipe } from 'app/core/utils/pipes/localized-date-pipe';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { UUID } from 'app/core/api/models/uuid';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import { PasswordResetService } from 'app/modules/user-management/utils/services/password-reset.service';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';

import { RoleNamePipe } from 'app/core/utils/pipes/role-name-pipe';

@Component({
  selector: 'app-user-detail',
  imports: [
    RoleNamePipe,
    TranslatePipe,
    Avatar,
    Tag,
    Button,
    Menu,
    SectionTitleComponent,
    DetailRowComponent,
    LocalizedDatePipe,
  ],
  templateUrl: './user-detail.component.html',
  host: { class: 'flex min-h-0 flex-col' },
})
export class UserDetailComponent {
  private readonly userService = inject(UserService);
  private readonly accountService = inject(AccountService);
  private readonly passwordReset = inject(PasswordResetService);

  readonly user = input.required<UserResponse>();
  readonly edit = output<UserResponse>();
  readonly remove = output<UserResponse>();
  readonly dismiss = output<void>();

  protected readonly fullName = computed(() =>
    getFullName(this.user().firstname, this.user().lastname),
  );
  protected readonly initials = computed(() =>
    getInitials(this.user().firstname, this.user().lastname),
  );
  private readonly isOwnAccount = computed(() =>
    isCurrentAccount(this.user().username, this.accountService.account()),
  );

  protected readonly canUpdate = computed(() =>
    this.accountService.hasPermission(UserManagementPermissions.USER_UPDATE),
  );
  private readonly canDelete = computed(() =>
    this.accountService.hasPermission(UserManagementPermissions.USER_DELETE),
  );
  private readonly canResetPassword = computed(() =>
    this.accountService.hasPermission(UserManagementPermissions.USER_PASSWORD_RESET),
  );

  protected readonly actions = computed<MenuItem[]>(() => {
    const resetPassword: MenuItem[] = this.canResetPassword()
      ? [
          {
            label: 'modules.user-management.reset-password.label',
            icon: 'pi pi-refresh',
            command: () => this.passwordReset.resetPassword(this.user().id),
          },
        ]
      : [];
    const remove: MenuItem[] = this.canDelete()
      ? [
          {
            label: 'general.button.label.delete',
            icon: 'pi pi-trash',
            danger: true,
            disabled: this.isOwnAccount(),
            command: () => this.remove.emit(this.user()),
          },
        ]
      : [];
    const separator: MenuItem[] =
      resetPassword.length && remove.length ? [{ separator: true }] : [];

    return [...resetPassword, ...separator, ...remove];
  });
  protected readonly hasActions = computed(() => this.canUpdate() || this.actions().length > 0);

  protected readonly audit = toSignal(
    toObservable(this.user).pipe(switchMap((user) => this.loadAudit(user.id))),
    { initialValue: undefined },
  );

  private loadAudit(id: UUID): Observable<Audit | undefined> {
    return this.userService.getUserById(id).pipe(
      retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }),
      map((user) => user.audit),
      catchError(() => of<Audit | undefined>(undefined)),
      startWith<Audit | undefined>(undefined),
    );
  }
}
