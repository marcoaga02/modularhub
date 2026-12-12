import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { of, Subject, throwError } from 'rxjs';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { Gender, Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import { UserFormComponent } from 'app/modules/user-management/pages/user-form/user-form.component';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';
import { PasswordResetService } from 'app/modules/user-management/utils/services/password-reset.service';

describe('UserFormComponent', () => {
  const FORM = 'modules.user-management.pages.user-form';
  const SAVE = `${FORM}.save`;
  const CREATE = `${FORM}.create`;
  const CANCEL = 'general.button.label.cancel';
  const CLOSE = 'general.button.label.close';
  const RESET_PASSWORD = 'modules.user-management.reset-password.label';
  const PASSWORD = 'Secret123!';

  const role: RoleSummary = {
    id: 'role-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    system: false,
    translations: [
      { language: Language.En, name: 'Operators', description: 'Operators description' },
    ],
  };
  const otherRole: RoleSummary = {
    id: 'other-role-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    system: false,
    translations: [
      { language: Language.En, name: 'Auditors', description: 'Auditors description' },
    ],
  };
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
    roles: [role],
  };
  const validInput = {
    firstname: 'Luigi',
    lastname: 'Verdi',
    gender: Gender.F,
    taxIdNumber: 'VRDLGU85B02F205X',
    mobileNumber: '3339876543',
    email: 'luigi@test.it',
    username: 'luigi.verdi',
    password: PASSWORD,
    passwordConfirmation: PASSWORD,
  };

  let fixture: ComponentFixture<UserFormComponent>;
  let ref: DynamicDialogRef;
  let closedWith: unknown[];
  let userService: {
    getAssignableRoles: ReturnType<typeof vi.fn>;
    getUserById: ReturnType<typeof vi.fn>;
    createUser: ReturnType<typeof vi.fn>;
    updateUser: ReturnType<typeof vi.fn>;
  };
  let confirmDialog: { confirm: ReturnType<typeof vi.fn> };
  let passwordReset: { resetPassword: ReturnType<typeof vi.fn> };
  let granted: string[];

  beforeEach(() => {
    granted = Object.values(UserManagementPermissions);
    ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    userService = {
      getAssignableRoles: vi.fn().mockReturnValue(of([role, otherRole])),
      getUserById: vi.fn().mockReturnValue(of(user)),
      createUser: vi.fn().mockReturnValue(of(user)),
      updateUser: vi.fn().mockReturnValue(of(user)),
    };
    confirmDialog = { confirm: vi.fn() };
    passwordReset = { resetPassword: vi.fn() };
  });

  function createComponent(userId?: UUID) {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: DynamicDialogConfig, useValue: { data: { userId } } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: UserService, useValue: userService },
        { provide: PasswordResetService, useValue: passwordReset },
        {
          provide: AccountService,
          useValue: { hasPermission: (permission: string) => granted.includes(permission) },
        },
      ],
    });
    fixture = TestBed.createComponent(UserFormComponent);
  }

  async function setUp(userId?: UUID) {
    createComponent(userId);
    await fixture.whenStable();
  }

  function form(): FormGroup | undefined {
    return fixture.debugElement
      .query(By.directive(FormGroupDirective))
      ?.injector.get(FormGroupDirective).form;
  }

  async function setFields(value: Record<string, unknown>) {
    form()!.patchValue(value);
    await fixture.whenStable();
  }

  function button(label: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label || instance.ariaLabel === label);
  }

  async function click(label: string) {
    button(label)!.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  describe('loading', () => {
    it('should load the assignable roles and start a new user with the password fields', async () => {
      await setUp();

      expect(userService.getAssignableRoles).toHaveBeenCalledOnce();
      expect(userService.getUserById).not.toHaveBeenCalled();
      expect(form()!.get('password')!.enabled).toBe(true);
      expect(form()!.get('passwordConfirmation')!.enabled).toBe(true);
      expect(form()!.get('enabled')!.value).toBe(false);
    });

    it('should show the form only when the edited user is loaded', async () => {
      const loadedUser = new Subject<UserResponse>();
      userService.getUserById.mockReturnValue(loadedUser);
      await setUp(user.id);

      expect(userService.getUserById).toHaveBeenCalledWith(user.id);
      expect(form()).toBeUndefined();
      expect(button(SAVE)!.disabled).toBe(true);

      loadedUser.next(user);
      await fixture.whenStable();

      expect(form()!.get('firstname')!.value).toBe('Mario');
      expect(form()!.get('roleIds')!.value).toEqual([role.id]);
      expect(button(SAVE)!.disabled).toBe(false);
    });

    it('should not ask for a password when editing', async () => {
      await setUp(user.id);

      expect(form()!.get('password')!.disabled).toBe(true);
      expect(form()!.get('passwordConfirmation')!.disabled).toBe(true);
      expect(form()!.valid).toBe(true);
    });

    it('should stop loading when the roles cannot be loaded', async () => {
      vi.useFakeTimers();
      userService.getAssignableRoles.mockReturnValue(throwError(() => new Error('unavailable')));
      createComponent();
      fixture.detectChanges();
      expect(form()).toBeUndefined();

      vi.advanceTimersByTime(MAX_RETRY_ATTEMPTS * RETRY_DELAY_MS);
      fixture.detectChanges();
      vi.useRealTimers();

      expect(form()).toBeDefined();
    });
  });

  describe('save', () => {
    it('should create the user with the password and close with the created user', async () => {
      await setUp();
      await setFields({ ...validInput, roleIds: [otherRole.id], enabled: true });

      await click(CREATE);

      expect(userService.createUser).toHaveBeenCalledWith({
        firstname: 'Luigi',
        lastname: 'Verdi',
        gender: Gender.F,
        language: Language.En,
        mobileNumber: '3339876543',
        taxIdNumber: 'VRDLGU85B02F205X',
        email: 'luigi@test.it',
        username: 'luigi.verdi',
        roleIds: [otherRole.id],
        enabled: true,
        password: PASSWORD,
      });
      expect(closedWith).toEqual([user]);
    });

    it('should update the user without the password and close with the updated user', async () => {
      await setUp(user.id);
      await setFields({ firstname: 'Marco', enabled: false });

      await click(SAVE);

      expect(userService.updateUser).toHaveBeenCalledWith(user.id, {
        firstname: 'Marco',
        lastname: 'Rossi',
        gender: Gender.M,
        language: Language.It,
        mobileNumber: '3331234567',
        taxIdNumber: 'RSSMRA80A01H501U',
        email: 'mario@test.it',
        username: 'mario.rossi',
        roleIds: [role.id],
        enabled: false,
      });
      expect(userService.createUser).not.toHaveBeenCalled();
      expect(closedWith).toEqual([user]);
    });

    it('should mark the invalid fields and not save an invalid form', async () => {
      await setUp();
      await setFields({ ...validInput, taxIdNumber: 'ABC' });

      await click(CREATE);

      expect(form()!.get('taxIdNumber')!.touched).toBe(true);
      expect(userService.createUser).not.toHaveBeenCalled();
      expect(closedWith).toEqual([]);
    });

    it('should not save when the passwords do not match', async () => {
      await setUp();
      await setFields({ ...validInput, passwordConfirmation: 'Other123!' });

      await click(CREATE);

      expect(form()!.hasError('passwordMismatch')).toBe(true);
      expect(userService.createUser).not.toHaveBeenCalled();
    });

    it('should stay open and allow to save again when the creation fails', async () => {
      userService.createUser.mockReturnValue(throwError(() => new Error('conflict')));
      await setUp();
      await setFields(validInput);

      await click(CREATE);

      expect(button(CREATE)!.loading).toBe(false);
      await click(CREATE);
      expect(userService.createUser).toHaveBeenCalledTimes(2);
      expect(closedWith).toEqual([]);
    });
  });

  describe('cancel', () => {
    it('should close without confirmation when nothing is changed in creation', async () => {
      await setUp();

      await click(CANCEL);

      expect(confirmDialog.confirm).not.toHaveBeenCalled();
      expect(closedWith).toEqual([undefined]);
    });

    it('should close from the header without confirmation when nothing is changed in edit', async () => {
      await setUp(user.id);

      await click(CLOSE);

      expect(confirmDialog.confirm).not.toHaveBeenCalled();
      expect(closedWith).toEqual([undefined]);
    });

    it('should close without confirmation when a changed field is restored', async () => {
      await setUp(user.id);
      await setFields({ firstname: 'Marco' });
      await setFields({ firstname: 'Mario' });

      await click(CANCEL);

      expect(confirmDialog.confirm).not.toHaveBeenCalled();
      expect(closedWith).toEqual([undefined]);
    });

    it('should ask a confirmation when the roles are changed', async () => {
      await setUp(user.id);
      await setFields({ roleIds: [role.id, otherRole.id] });

      await click(CANCEL);

      expect(confirmDialog.confirm).toHaveBeenCalledOnce();
      expect(closedWith).toEqual([]);
    });

    it('should not ask a confirmation when the same roles are selected in another order', async () => {
      userService.getUserById.mockReturnValue(of({ ...user, roles: [role, otherRole] }));
      await setUp(user.id);
      await setFields({ roleIds: [otherRole.id, role.id] });

      await click(CANCEL);

      expect(confirmDialog.confirm).not.toHaveBeenCalled();
    });

    it('should close without result only after the confirmation is accepted', async () => {
      await setUp();
      await setFields({ firstname: 'Luigi' });

      await click(CANCEL);
      expect(confirmDialog.confirm).toHaveBeenCalledWith(
        `${FORM}.confirmation-cancel-dialog.title`,
        `${FORM}.confirmation-cancel-dialog.message`,
        expect.any(Function),
      );
      expect(closedWith).toEqual([]);

      confirmDialog.confirm.mock.lastCall![2]();

      expect(closedWith).toEqual([undefined]);
    });
  });

  describe('password reset', () => {
    it('should reset the password of the edited user', async () => {
      await setUp(user.id);

      await click(RESET_PASSWORD);

      expect(passwordReset.resetPassword).toHaveBeenCalledWith(user.id);
    });

    it('should not offer the password reset without its permission', async () => {
      granted = [UserManagementPermissions.USER_UPDATE];
      await setUp(user.id);

      expect(button(RESET_PASSWORD)).toBeUndefined();
    });
  });

  describe('without the role assignment permission', () => {
    beforeEach(() => {
      granted = [UserManagementPermissions.USER_CREATE, UserManagementPermissions.USER_UPDATE];
    });

    it('should load the edited user without the assignable roles', async () => {
      await setUp(user.id);

      expect(userService.getAssignableRoles).not.toHaveBeenCalled();
      expect(form()!.get('firstname')!.value).toBe('Mario');
    });

    it('should update the user keeping the same roles', async () => {
      await setUp(user.id);
      await setFields({ firstname: 'Marco' });

      await click(SAVE);

      expect(userService.updateUser).toHaveBeenCalledWith(
        user.id,
        expect.objectContaining({ firstname: 'Marco', roleIds: [role.id] }),
      );
    });

    it('should create the user without roles', async () => {
      await setUp();
      await setFields(validInput);

      await click(CREATE);

      expect(userService.createUser).toHaveBeenCalledWith(
        expect.objectContaining({ username: 'luigi.verdi', roleIds: [] }),
      );
    });
  });
});
