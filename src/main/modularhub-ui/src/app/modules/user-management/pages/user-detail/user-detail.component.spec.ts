import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { MenuItem } from 'primeng/api';
import { Button } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { Account, Gender, Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { DetailRowComponent } from 'app/core/components/detail-row/detail-row.component';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import { UserDetailComponent } from 'app/modules/user-management/pages/user-detail/user-detail.component';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';
import { PasswordResetService } from 'app/modules/user-management/utils/services/password-reset.service';

describe('UserDetailComponent', () => {
  const EDIT = 'modules.user-management.pages.user-detail.edit';
  const CLOSE = 'general.button.label.close';
  const ASSIGN_ROLES = 'modules.user-management.pages.user-detail.roles.aria-label';
  const RESET_PASSWORD = 'modules.user-management.reset-password.label';
  const DELETE = 'general.button.label.delete';
  const CREATED_ON = 'model.audit.created-on';
  const UPDATED_ON = 'model.audit.updated-on';

  const user: UserResponse = {
    id: 'user-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    gender: Gender.M,
    language: Language.It,
    mobileNumber: '3331234567',
    taxIdNumber: 'RSSMRA80A01H501U',
    email: 'mario@test.it',
    username: 'mario.rossi',
    enabled: true,
    roles: [],
  };
  const luigi: UserResponse = { ...user, id: 'luigi-id' as UUID, username: 'luigi.verdi' };
  const admin: UserResponse = {
    ...user,
    roles: [
      { id: 'admin-id' as UUID, namespace: 'CORE', admin: true, system: true, translations: [] },
    ],
  };
  const loadedUser: UserResponse = {
    ...user,
    audit: {
      createdOn: '2026-01-01T10:00:00Z',
      createdBy: 'Admin',
      updatedOn: '2026-01-02T10:00:00Z',
      updatedBy: 'Luigi Verdi',
    },
  };
  const account: Account = {
    identityId: 'identity-id',
    email: 'admin@test.it',
    username: 'admin',
    firstName: 'Admin',
    lastName: 'Admin',
    admin: false,
    permissions: [],
    preferences: { language: Language.En },
  };

  let fixture: ComponentFixture<UserDetailComponent>;
  let userService: { getUserById: Mock<(id: UUID) => unknown> };
  let passwordReset: { resetPassword: Mock<(id: UUID) => void> };
  let granted: string[];

  beforeEach(() => {
    granted = Object.values(UserManagementPermissions);
    userService = { getUserById: vi.fn().mockReturnValue(of(loadedUser)) };
    passwordReset = { resetPassword: vi.fn() };
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  async function createComponent(signedIn: Account = account) {
    await TestBed.configureTestingModule({
      imports: [UserDetailComponent],
      providers: [
        provideTranslateService({ lang: 'en' }),
        { provide: UserService, useValue: userService },
        { provide: PasswordResetService, useValue: passwordReset },
        {
          provide: AccountService,
          useValue: {
            account: signal(signedIn).asReadonly(),
            hasPermission: (permission: string) => granted.includes(permission),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UserDetailComponent);
  }

  async function setUp(shown: UserResponse = user, signedIn: Account = account) {
    await createComponent(signedIn);
    await show(shown);
  }

  async function show(shown: UserResponse) {
    fixture.componentRef.setInput('user', shown);
    await fixture.whenStable();
  }

  function rowLabels(): string[] {
    return fixture.debugElement
      .queryAll(By.directive(DetailRowComponent))
      .map((row) => row.componentInstance.label());
  }

  function button(name: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((b) => b.label === name || b.ariaLabel === name);
  }

  function menu(): Menu | undefined {
    return fixture.debugElement.query(By.directive(Menu))?.componentInstance;
  }

  function menuItem(label: string): MenuItem | undefined {
    return menu()?.model?.find((item) => item.label === label);
  }

  describe('audit', () => {
    it('should load the audit of the shown user and show it', async () => {
      await setUp();

      expect(userService.getUserById).toHaveBeenCalledWith(user.id);
      expect(rowLabels()).toContain(CREATED_ON);
      expect(rowLabels()).toContain(UPDATED_ON);
    });

    it('should not show the audit when it cannot be loaded', async () => {
      userService.getUserById.mockReturnValue(throwError(() => new Error('not found')));
      vi.useFakeTimers();
      await createComponent();

      fixture.componentRef.setInput('user', user);
      fixture.detectChanges();
      vi.advanceTimersByTime(MAX_RETRY_ATTEMPTS * RETRY_DELAY_MS);
      fixture.detectChanges();

      expect(rowLabels()).not.toContain(CREATED_ON);
    });

    it('should show the audit of the last shown user when an earlier request answers later', async () => {
      const slowMario = new Subject<UserResponse>();
      userService.getUserById.mockImplementation((id) =>
        id === user.id ? slowMario : of({ ...luigi, audit: { createdOn: '2026-03-01T10:00:00Z' } }),
      );
      await setUp();

      await show(luigi);
      slowMario.next(loadedUser);
      await fixture.whenStable();

      expect(rowLabels()).toContain(CREATED_ON);
      expect(rowLabels()).not.toContain(UPDATED_ON);
    });

    it('should reload the audit when the same user is shown again with new data', async () => {
      await setUp();

      await show({ ...user, firstname: 'Marco' });

      expect(userService.getUserById).toHaveBeenCalledTimes(2);
    });
  });

  describe('actions', () => {
    it('should emit the user to edit', async () => {
      await setUp();
      const edited = vi.fn<(u: UserResponse) => void>();
      fixture.componentInstance.edit.subscribe(edited);

      button(EDIT)!.onClick.emit(new MouseEvent('click'));

      expect(edited).toHaveBeenCalledWith(user);
    });

    it('should emit the user to assign roles to', async () => {
      await setUp();
      const assigned = vi.fn<(u: UserResponse) => void>();
      fixture.componentInstance.assignRoles.subscribe(assigned);

      button(ASSIGN_ROLES)!.onClick.emit(new MouseEvent('click'));

      expect(assigned).toHaveBeenCalledWith(user);
    });

    it('should emit the dismiss request when it is closed', async () => {
      await setUp();
      const dismissed = vi.fn<() => void>();
      fixture.componentInstance.dismiss.subscribe(dismissed);

      button(CLOSE)!.onClick.emit(new MouseEvent('click'));

      expect(dismissed).toHaveBeenCalledOnce();
    });

    it('should reset the password of the user from the actions menu', async () => {
      await setUp();

      menuItem(RESET_PASSWORD)!.command!({});

      expect(passwordReset.resetPassword).toHaveBeenCalledWith(user.id);
    });

    it('should emit the user to remove from the actions menu', async () => {
      await setUp();
      const removed = vi.fn<(u: UserResponse) => void>();
      fixture.componentInstance.remove.subscribe(removed);

      menuItem(DELETE)!.command!({});

      expect(removed).toHaveBeenCalledWith(user);
    });
  });

  describe('permissions', () => {
    it('should disable the delete action on the account the user is signed in with', async () => {
      await setUp(user, { ...account, username: user.username });

      expect(menuItem(DELETE)!.disabled).toBe(true);
    });

    it('should not show the edit button without the update permission', async () => {
      granted = [UserManagementPermissions.USER_DELETE];
      await setUp();

      expect(button(EDIT)).toBeUndefined();
      expect(menuItem(DELETE)).toBeDefined();
    });

    it('should not show the roles button without the role assignment permission', async () => {
      granted = [UserManagementPermissions.USER_UPDATE];
      await setUp();

      expect(button(ASSIGN_ROLES)).toBeUndefined();
      expect(button(EDIT)).toBeDefined();
    });

    it('should not show any action without permissions', async () => {
      granted = [UserManagementPermissions.USER_READ];
      await setUp();

      expect(button(EDIT)).toBeUndefined();
      expect(button(ASSIGN_ROLES)).toBeUndefined();
      expect(menu()).toBeUndefined();
    });

    it('should not show any action on an admin to who is not admin', async () => {
      await setUp(admin);

      expect(button(EDIT)).toBeUndefined();
      expect(button(ASSIGN_ROLES)).toBeUndefined();
      expect(menu()).toBeUndefined();
    });

    it('should show the actions on an admin to another admin', async () => {
      await setUp(admin, { ...account, admin: true });

      expect(button(EDIT)).toBeDefined();
      expect(button(ASSIGN_ROLES)).toBeDefined();
      expect(menuItem(RESET_PASSWORD)).toBeDefined();
      expect(menuItem(DELETE)).toBeDefined();
    });
  });
});
