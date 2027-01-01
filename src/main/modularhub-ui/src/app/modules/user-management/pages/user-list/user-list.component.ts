import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Skeleton } from 'primeng/skeleton';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { Tooltip } from 'primeng/tooltip';
import { catchError, debounceTime, EMPTY, Subject, switchMap } from 'rxjs';
import { HttpHeader } from 'app/core/api/http-header';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { PersonAvatarComponent } from 'app/core/components/person-avatar/person-avatar.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { range } from 'app/core/utils/functions/collection.utils';
import { offsetAfterRemoval } from 'app/core/utils/functions/pagination.utils';
import { getFullName } from 'app/core/utils/functions/person-name.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import { UserCriteria } from 'app/modules/user-management/api/user-criteria';
import { UserDetailComponent } from 'app/modules/user-management/pages/user-detail/user-detail.component';
import {
  UserFormComponent,
  UserFormConfig,
} from 'app/modules/user-management/pages/user-form/user-form.component';
import {
  UserRolesFormComponent,
  UserRolesFormConfig,
} from 'app/modules/user-management/pages/user-roles-form/user-roles-form.component';
import { UserRoleTagsComponent } from 'app/modules/user-management/pages/user-role-tags/user-role-tags.component';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';

const SKELETON_ROWS = 8;

@Component({
  selector: 'app-user-list',
  imports: [
    FormsModule,
    TranslatePipe,
    PersonAvatarComponent,
    Button,
    IconField,
    InputIcon,
    InputText,
    Skeleton,
    TableModule,
    Tag,
    Tooltip,
    TemplateItemDirective,
    ItemCountComponent,
    LoadErrorComponent,
    UserDetailComponent,
    UserRoleTagsComponent,
    EmptyStateComponent,
  ],
  templateUrl: './user-list.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class UserListComponent {
  private readonly dialogService = inject(DialogService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly notifications = inject(NotificationService);
  private readonly userService = inject(UserService);
  private readonly accountService = inject(AccountService);

  protected readonly getFullName = getFullName;
  protected readonly skeletonRows = range(SKELETON_ROWS);

  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly users = signal<UserResponse[]>([]);
  protected readonly selectedUserId = signal<UUID | null>(null);
  protected readonly totalRecords = signal(0);
  protected readonly first = signal(0);
  protected readonly criteria = new UserCriteria(0, 20);
  protected readonly filterSubject = new Subject<void>();
  private readonly loadSubject = new Subject<void>();

  protected readonly selectedUser = computed(
    () => this.users().find((user) => user.id === this.selectedUserId()) ?? null,
  );
  protected readonly showSkeleton = computed(() => this.loading() && !this.users().length);
  protected readonly isEmpty = computed(
    () => !this.loading() && !this.loadFailed() && this.totalRecords() === 0,
  );
  protected readonly canCreate = computed(() =>
    this.accountService.hasPermission(UserManagementPermissions.USER_CREATE),
  );
  protected readonly canAssignRoles = computed(() =>
    this.accountService.hasPermission(UserManagementPermissions.USER_ROLE_ASSIGNMENT),
  );

  constructor() {
    this.filterSubject
      .pipe(debounceTime(200), takeUntilDestroyed())
      .subscribe(() => this.loadFirstPage());
    this.loadSubject
      .pipe(
        switchMap(() => this.fetchPage()),
        takeUntilDestroyed(),
      )
      .subscribe((response) => {
        this.users.set(response.body ?? []);
        this.totalRecords.set(Number(response.headers.get(HttpHeader.TotalCount)));
        this.loading.set(false);
      });
  }

  protected loadPage() {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.loadSubject.next();
  }

  protected onAddClick() {
    this.dialogService
      .open<UserFormComponent, UserFormConfig>(UserFormComponent, {
        ...FORM_DIALOG_CONFIG,
        data: {},
      })
      ?.onClose.subscribe((created: UserResponse | undefined) => {
        if (!created) {
          return;
        }

        this.notifications.success('modules.user-management.pages.user-list.creation-message');
        this.loadFirstPage();
        if (this.canAssignRoles()) {
          this.openRolesDialog(created);
        }
      });
  }

  protected onClearFiltersClick() {
    this.criteria.filter.text = '';
    this.loadFirstPage();
  }

  protected onLazyLoad(event: TableLazyLoadEvent) {
    this.criteria.offset = event.first ?? 0;
    this.criteria.limit = event.rows ?? this.criteria.limit;

    this.loadPage();
  }

  protected onSelectionChange(user: UserResponse | null) {
    this.selectedUserId.set(user?.id ?? null);
  }

  protected onEdit(user: UserResponse) {
    this.dialogService
      .open<UserFormComponent, UserFormConfig>(UserFormComponent, {
        ...FORM_DIALOG_CONFIG,
        data: { userId: user.id },
      })
      ?.onClose.subscribe((updated: UserResponse | undefined) => {
        if (updated) {
          this.onUserUpdated(user, 'modules.user-management.pages.user-list.edit-message');
        }
      });
  }

  protected onAssignRoles(user: UserResponse) {
    this.openRolesDialog(user);
  }

  protected onRemove(user: UserResponse) {
    this.confirmDialog.confirm(
      'modules.user-management.pages.user-list.confirmation-delete-dialog.title',
      'modules.user-management.pages.user-list.confirmation-delete-dialog.message',
      () => this.deleteUser(user),
    );
  }

  private openRolesDialog(user: UserResponse) {
    this.dialogService
      .open<UserRolesFormComponent, UserRolesFormConfig>(UserRolesFormComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '36rem',
        data: { user },
      })
      ?.onClose.subscribe((updated: UserResponse | undefined) => {
        if (updated) {
          this.onUserUpdated(user, 'modules.user-management.pages.user-list.roles-message');
        }
      });
  }

  private onUserUpdated(user: UserResponse, messageKey: string) {
    if (isCurrentAccount(user.username, this.accountService.account())) {
      void this.accountService.reload();
    }

    this.notifications.success(messageKey);
    this.loadPage();
  }

  private fetchPage() {
    return this.userService.getUsers(this.criteria).pipe(
      catchError(() => {
        this.loading.set(false);
        this.loadFailed.set(!this.users().length);
        return EMPTY;
      }),
    );
  }

  private loadFirstPage() {
    this.criteria.offset = 0;
    this.first.set(0);

    this.loadPage();
  }

  private loadPageAfterRemoval() {
    this.criteria.offset = offsetAfterRemoval(
      this.criteria.offset,
      this.criteria.limit,
      this.users().length,
    );
    this.first.set(this.criteria.offset);

    this.loadPage();
  }

  private deleteUser(user: UserResponse) {
    this.userService.deleteUser(user.id).subscribe({
      next: () => {
        this.notifications.success('modules.user-management.pages.user-list.delete-message');
        this.loadPageAfterRemoval();
      },
      error: () => this.loadPage(),
    });
  }
}
