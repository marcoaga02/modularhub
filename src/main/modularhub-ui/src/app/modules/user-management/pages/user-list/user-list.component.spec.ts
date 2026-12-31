import { HttpHeaders, HttpResponse } from '@angular/common/http';
import { signal, Signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Skeleton } from 'primeng/skeleton';
import { Table } from 'primeng/table';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { Account, Gender, Language } from 'app/core/api/generated';
import { HttpHeader } from 'app/core/api/http-header';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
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
import { UserListComponent } from 'app/modules/user-management/pages/user-list/user-list.component';
import {
  UserRolesFormComponent,
  UserRolesFormConfig,
} from 'app/modules/user-management/pages/user-roles-form/user-roles-form.component';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';

describe('UserListComponent', () => {
  const LIST = 'modules.user-management.pages.user-list';
  const NEW_USER = `${LIST}.new-user`;
  const FILTER_DEBOUNCE_MS = 200;
  const PAGE_SIZE = 20;

  const mario = userWith('mario-id', 'mario');
  const luigi = userWith('luigi-id', 'luigi');
  const account: Account = {
    identityId: 'identity-id',
    email: 'mario@test.it',
    username: 'mario',
    firstName: 'Mario',
    lastName: 'Rossi',
    admin: false,
    permissions: [],
    preferences: { language: Language.It },
  };

  function userWith(id: string, username: string): UserResponse {
    return {
      id: id as UUID,
      firstname: username,
      lastname: 'Rossi',
      gender: Gender.M,
      taxIdNumber: 'RSSMRA80A01H501U',
      email: `${username}@test.it`,
      username,
      enabled: true,
      roles: [],
    };
  }

  function page(users: UserResponse[] | null, total = users?.length ?? 0) {
    return of(
      new HttpResponse({
        body: users,
        headers: new HttpHeaders({ [HttpHeader.TotalCount]: String(total) }),
      }),
    );
  }

  let fixture: ComponentFixture<UserListComponent>;
  let userService: {
    getUsers: Mock<(criteria: UserCriteria) => Observable<HttpResponse<UserResponse[] | null>>>;
    getUserById: Mock<(id: UUID) => Observable<UserResponse>>;
    deleteUser: Mock<(id: UUID) => Observable<void>>;
  };
  let accountService: {
    account: Signal<Account | null>;
    reload: Mock<() => Promise<void>>;
    hasPermission: (permission: string) => boolean;
  };
  let granted: string[];
  let dialogService: {
    open: Mock<
      (
        component: unknown,
        config: { data: UserFormConfig & Partial<UserRolesFormConfig>; width?: string },
      ) => { onClose: Observable<UserResponse | undefined> }
    >;
  };
  let formDialogClose: Subject<UserResponse | undefined>;
  let confirmDialog: {
    confirm: Mock<(title: string, message: string, accept: () => void) => void>;
  };
  let notifications: { success: Mock };

  beforeEach(() => {
    notifications = { success: vi.fn() };
    granted = Object.values(UserManagementPermissions);
    userService = {
      getUsers: vi.fn().mockReturnValue(page([mario, luigi])),
      getUserById: vi.fn().mockReturnValue(of(mario)),
      deleteUser: vi.fn().mockReturnValue(of(undefined)),
    };
    accountService = {
      account: signal(account).asReadonly(),
      reload: vi.fn().mockResolvedValue(undefined),
      hasPermission: (permission) => granted.includes(permission),
    };
    dialogService = {
      open: vi.fn(() => {
        formDialogClose = new Subject();
        return { onClose: formDialogClose.asObservable() };
      }),
    };
    confirmDialog = { confirm: vi.fn() };
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  async function createComponent() {
    await TestBed.configureTestingModule({
      imports: [UserListComponent],
      providers: [
        provideTranslateService({ lang: 'en' }),
        { provide: NotificationService, useValue: notifications },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: UserService, useValue: userService },
        { provide: AccountService, useValue: accountService },
        { provide: DialogService, useValue: dialogService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UserListComponent);
  }

  async function setUp() {
    await createComponent();
    await fixture.whenStable();
  }

  function loadError(): LoadErrorComponent | undefined {
    return fixture.debugElement.query(By.directive(LoadErrorComponent))?.componentInstance;
  }

  async function retry() {
    loadError()!.retry.emit();
    await fixture.whenStable();
  }

  function isSkeletonShown(): boolean {
    return fixture.debugElement.query(By.directive(Skeleton)) !== null;
  }

  function table(): Table {
    return fixture.debugElement.query(By.directive(Table)).componentInstance;
  }

  function detail(): UserDetailComponent | undefined {
    return fixture.debugElement.query(By.directive(UserDetailComponent))?.componentInstance;
  }

  function button(label: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((b) => b.label === label);
  }

  async function click(label: string) {
    button(label)!.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  async function goToPage(first: number, rows = PAGE_SIZE) {
    table().firstChange.emit(first);
    table().onLazyLoad.emit({ first, rows });
    await fixture.whenStable();
  }

  async function select(user: UserResponse) {
    table().selectionChange.emit(user);
    await fixture.whenStable();
  }

  function type(text: string) {
    fixture.debugElement.query(By.directive(NgModel)).injector.get(NgModel).viewToModelUpdate(text);
  }

  function lastCriteria(): UserCriteria {
    return userService.getUsers.mock.lastCall![0];
  }

  describe('loading', () => {
    it('should load the first page and show the users with their total', async () => {
      userService.getUsers.mockReturnValue(page([mario, luigi], 42));

      await setUp();

      expect(lastCriteria().page).toBe(0);
      expect(lastCriteria().size).toBe(PAGE_SIZE);
      expect(table().value).toEqual([mario, luigi]);
      expect(table().totalRecords).toBe(42);
      expect(isSkeletonShown()).toBe(false);
    });

    it('should show the skeleton only until the first users arrive', async () => {
      const firstPage = new Subject<HttpResponse<UserResponse[] | null>>();
      userService.getUsers.mockReturnValue(firstPage);
      await setUp();
      expect(isSkeletonShown()).toBe(true);
      firstPage.next(new HttpResponse({ body: [mario, luigi], headers: new HttpHeaders() }));
      userService.getUsers.mockReturnValue(new Subject());

      await goToPage(20);

      expect(isSkeletonShown()).toBe(false);
      expect(table().value).toEqual([mario, luigi]);
    });

    it('should load the page and the page size requested by the paginator', async () => {
      await setUp();

      await goToPage(20, 10);

      expect(lastCriteria().page).toBe(2);
      expect(lastCriteria().size).toBe(10);
    });

    it('should load the users again on retry when they cannot be loaded', async () => {
      userService.getUsers.mockReturnValue(throwError(() => new Error('unavailable')));
      await setUp();
      expect(isSkeletonShown()).toBe(false);
      userService.getUsers.mockReturnValue(page([mario, luigi]));

      await retry();

      expect(loadError()).toBeUndefined();
      expect(table().value).toEqual([mario, luigi]);
    });

    it('should keep the users already shown when another page cannot be loaded', async () => {
      userService.getUsers.mockReturnValue(page([mario, luigi], 42));
      await setUp();
      userService.getUsers.mockReturnValue(throwError(() => new Error('unavailable')));

      await goToPage(20);

      expect(loadError()).toBeUndefined();
      expect(table().value).toEqual([mario, luigi]);
    });
  });

  describe('filter', () => {
    it('should reload the first page filtered by the typed text after a pause', async () => {
      userService.getUsers.mockReturnValue(page([mario, luigi], 60));
      await setUp();
      await goToPage(40);
      const loadsBefore = userService.getUsers.mock.calls.length;
      vi.useFakeTimers();

      type('mar');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS - 1);
      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore);
      vi.advanceTimersByTime(1);

      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().filter.text).toBe('mar');
      expect(lastCriteria().offset).toBe(0);
      fixture.detectChanges();
      expect(table().first).toBe(0);
    });

    it('should ignore the users of the previous search when they arrive late', async () => {
      await setUp();
      const late = new Subject<HttpResponse<UserResponse[] | null>>();
      vi.useFakeTimers();
      userService.getUsers.mockReturnValue(late);
      type('m');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS);
      userService.getUsers.mockReturnValue(page([mario]));
      type('mario');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS);

      late.next(new HttpResponse({ body: [mario, luigi], headers: new HttpHeaders() }));
      fixture.detectChanges();

      expect(table().value).toEqual([mario]);
      expect(table().totalRecords).toBe(1);
    });

    it('should still search after a load that failed', async () => {
      await setUp();
      vi.useFakeTimers();
      userService.getUsers.mockReturnValue(throwError(() => new Error('unavailable')));
      type('m');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS);
      userService.getUsers.mockReturnValue(page([mario]));

      type('mario');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS);
      fixture.detectChanges();

      expect(table().value).toEqual([mario]);
    });

    it('should clear the filter and go back to the first page', async () => {
      userService.getUsers.mockReturnValue(page([mario, luigi], 60));
      await setUp();
      await goToPage(20);
      userService.getUsers.mockReturnValue(page([]));
      vi.useFakeTimers();
      type('zzz');
      vi.advanceTimersByTime(FILTER_DEBOUNCE_MS);
      fixture.detectChanges();
      userService.getUsers.mockReturnValue(page([mario, luigi]));

      fixture.debugElement
        .query(By.directive(EmptyStateComponent))
        .componentInstance.clearFilters.emit();
      fixture.detectChanges();

      expect(lastCriteria().filter.text).toBe('');
      expect(lastCriteria().offset).toBe(0);
      expect(table().first).toBe(0);
      expect(table().value).toEqual([mario, luigi]);
    });
  });

  describe('add', () => {
    it('should not show the new user button without the create permission', async () => {
      granted = [UserManagementPermissions.USER_READ, UserManagementPermissions.USER_UPDATE];
      await setUp();

      expect(button(NEW_USER)).toBeUndefined();
    });

    it('should open the user form without a user', async () => {
      await setUp();

      await click(NEW_USER);

      const [component, config] = dialogService.open.mock.lastCall!;
      expect(component).toBe(UserFormComponent);
      expect(config.data.userId).toBeUndefined();
    });

    it('should show a message and reload the first page when a user is created', async () => {
      userService.getUsers.mockReturnValue(page([mario, luigi], 60));
      await setUp();
      await goToPage(20);
      await click(NEW_USER);
      const loadsBefore = userService.getUsers.mock.calls.length;

      formDialogClose.next(luigi);
      await fixture.whenStable();

      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${LIST}.creation-message`);
      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(lastCriteria().offset).toBe(0);
      expect(table().first).toBe(0);
    });

    it('should open the roles of the created user with the role assignment permission', async () => {
      await setUp();
      await click(NEW_USER);

      formDialogClose.next(luigi);
      await fixture.whenStable();

      const [component, config] = dialogService.open.mock.lastCall!;
      expect(component).toBe(UserRolesFormComponent);
      expect(config.data.user).toEqual(luigi);
    });

    it('should not open the roles of the created user without the role assignment permission', async () => {
      granted = [UserManagementPermissions.USER_CREATE];
      await setUp();
      await click(NEW_USER);

      formDialogClose.next(luigi);
      await fixture.whenStable();

      expect(dialogService.open).toHaveBeenCalledOnce();
    });

    it('should do nothing when the user form is closed without result', async () => {
      await setUp();
      await click(NEW_USER);
      const loadsBefore = userService.getUsers.mock.calls.length;

      formDialogClose.next(undefined);

      expect(notifications.success).not.toHaveBeenCalled();
      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore);
    });
  });

  describe('detail', () => {
    it('should show the detail of the selected user', async () => {
      await setUp();

      await select(luigi);

      expect(detail()!.user()).toEqual(luigi);
    });

    it('should close the detail when the selected user is unselected', async () => {
      await setUp();
      await select(luigi);

      table().selectionChange.emit(null);
      await fixture.whenStable();

      expect(detail()).toBeUndefined();
    });

    it('should close the detail when it is dismissed', async () => {
      await setUp();
      await select(luigi);

      detail()!.dismiss.emit();
      await fixture.whenStable();

      expect(detail()).toBeUndefined();
    });
  });

  describe('edit', () => {
    it('should open the user form with the user to edit', async () => {
      await setUp();
      await select(luigi);

      detail()!.edit.emit(luigi);

      expect(dialogService.open.mock.lastCall![1].data.userId).toBe(luigi.id);
    });

    it('should show a message, reload the page and keep the detail updated when a user is edited', async () => {
      await setUp();
      await select(luigi);
      detail()!.edit.emit(luigi);
      const updated = { ...luigi, email: 'luigi@new.it' };
      userService.getUsers.mockReturnValue(page([mario, updated]));

      formDialogClose.next(updated);
      await fixture.whenStable();

      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${LIST}.edit-message`);
      expect(detail()!.user()).toEqual(updated);
      expect(accountService.reload).not.toHaveBeenCalled();
    });

    it('should reload the current account when the current account is edited', async () => {
      await setUp();
      await select(mario);
      detail()!.edit.emit(mario);

      formDialogClose.next(mario);
      await fixture.whenStable();

      expect(accountService.reload).toHaveBeenCalledOnce();
    });
  });

  describe('roles', () => {
    it('should open the roles of the user in a narrow dialog', async () => {
      await setUp();
      await select(luigi);

      detail()!.assignRoles.emit(luigi);

      const [component, config] = dialogService.open.mock.lastCall!;
      expect(component).toBe(UserRolesFormComponent);
      expect(config.data.user).toEqual(luigi);
      expect(config.width).toBe('36rem');
    });

    it('should show a message and reload the page when the roles are saved', async () => {
      await setUp();
      await select(luigi);
      detail()!.assignRoles.emit(luigi);
      const loadsBefore = userService.getUsers.mock.calls.length;

      formDialogClose.next(luigi);
      await fixture.whenStable();

      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${LIST}.roles-message`);
      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore + 1);
      expect(accountService.reload).not.toHaveBeenCalled();
    });

    it('should reload the current account when its roles are saved', async () => {
      await setUp();
      await select(mario);
      detail()!.assignRoles.emit(mario);

      formDialogClose.next(mario);
      await fixture.whenStable();

      expect(accountService.reload).toHaveBeenCalledOnce();
    });

    it('should do nothing when the roles dialog is closed without result', async () => {
      await setUp();
      await select(luigi);
      detail()!.assignRoles.emit(luigi);
      const loadsBefore = userService.getUsers.mock.calls.length;

      formDialogClose.next(undefined);

      expect(notifications.success).not.toHaveBeenCalled();
      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore);
    });
  });

  describe('delete', () => {
    it('should delete the user only after confirmation', async () => {
      await setUp();
      await select(luigi);

      detail()!.remove.emit(luigi);

      expect(confirmDialog.confirm).toHaveBeenCalledWith(
        `${LIST}.confirmation-delete-dialog.title`,
        `${LIST}.confirmation-delete-dialog.message`,
        expect.any(Function),
      );
      expect(userService.deleteUser).not.toHaveBeenCalled();
    });

    it('should show a message, reload the page and close the detail when the user is deleted', async () => {
      await setUp();
      await select(luigi);
      detail()!.remove.emit(luigi);
      userService.getUsers.mockReturnValue(page([mario]));

      confirmDialog.confirm.mock.lastCall![2]();
      await fixture.whenStable();

      expect(userService.deleteUser).toHaveBeenCalledWith(luigi.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(`${LIST}.delete-message`);
      expect(table().value).toEqual([mario]);
      expect(detail()).toBeUndefined();
    });

    it('should reload the page without a message when the user cannot be deleted', async () => {
      userService.deleteUser.mockReturnValue(throwError(() => new Error('conflict')));
      await setUp();
      await select(luigi);
      detail()!.remove.emit(luigi);
      const loadsBefore = userService.getUsers.mock.calls.length;

      confirmDialog.confirm.mock.lastCall![2]();
      await fixture.whenStable();

      expect(notifications.success).not.toHaveBeenCalled();
      expect(userService.getUsers).toHaveBeenCalledTimes(loadsBefore + 1);
    });

    it('should go back to the previous page when the last user of a page is deleted', async () => {
      userService.getUsers.mockReturnValue(page([mario, luigi], 41));
      await setUp();
      userService.getUsers.mockReturnValue(page([luigi], 41));
      await goToPage(40);
      await select(luigi);
      detail()!.remove.emit(luigi);
      userService.getUsers.mockReturnValue(page([mario, luigi], 40));

      confirmDialog.confirm.mock.lastCall![2]();
      await fixture.whenStable();

      expect(lastCriteria().offset).toBe(20);
      expect(table().first).toBe(20);
    });
  });
});
