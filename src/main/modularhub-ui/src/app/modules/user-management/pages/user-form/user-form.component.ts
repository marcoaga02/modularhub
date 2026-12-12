import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { retry } from 'rxjs';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Divider } from 'primeng/divider';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { InputText } from 'primeng/inputtext';
import { Listbox } from 'primeng/listbox';
import { Message } from 'primeng/message';
import { Password } from 'primeng/password';
import { ProgressSpinner } from 'primeng/progressspinner';
import { Select } from 'primeng/select';
import { SelectButton } from 'primeng/selectbutton';
import { Tag } from 'primeng/tag';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { Gender, Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { DEFAULT_LANGUAGE, LANGUAGES } from 'app/core/utils/constants/languages';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { formSnapshot } from 'app/core/utils/functions/form.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { getRoleName } from 'app/core/utils/functions/role-name.utils';
import { RoleNamePipe } from 'app/core/utils/pipes/role-name-pipe';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { UserCreateRequest, UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import {
  passwordsMatch,
  toUserFormValue,
  toUserRequest,
} from 'app/modules/user-management/pages/user-form/user-form.utils';
import { UserManagementPermissions } from 'app/modules/user-management/utils/constants/permissions';
import { PasswordResetService } from 'app/modules/user-management/utils/services/password-reset.service';

export type UserFormConfig = { userId?: UUID };

const ERRORS = 'modules.user-management.pages.user-form.errors';

const PATTERN_ERRORS: Record<string, string> = {
  taxIdNumber: `${ERRORS}.tax-id-number`,
  mobileNumber: `${ERRORS}.mobile-number`,
};

@Component({
  selector: 'app-user-form',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Avatar,
    Button,
    Divider,
    InputText,
    Listbox,
    Message,
    Password,
    ProgressSpinner,
    Select,
    SelectButton,
    Tag,
    ToggleSwitch,
    SectionTitleComponent,
    RoleNamePipe,
  ],
  templateUrl: './user-form.component.html',
  styleUrl: './user-form.component.css',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class UserFormComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly config = inject<DynamicDialogConfig<UserFormConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly userService = inject(UserService);
  private readonly passwordReset = inject(PasswordResetService);
  private readonly accountService = inject(AccountService);
  private readonly currentLang = injectCurrentLang();

  protected readonly isUserEdit = this.config.data?.userId !== undefined;
  protected readonly canAssignRoles = this.accountService.hasPermission(
    UserManagementPermissions.USER_ROLE_ASSIGNMENT,
  );
  protected readonly canResetPassword = this.accountService.hasPermission(
    UserManagementPermissions.USER_PASSWORD_RESET,
  );
  protected readonly languages = LANGUAGES;
  protected readonly genders = [
    { value: Gender.M, label: 'model.gender.male' },
    { value: Gender.F, label: 'model.gender.female' },
  ];

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly userEdited = signal<UserResponse | undefined>(undefined);
  protected readonly roles = signal<RoleSummary[]>([]);
  protected readonly userForm = this.formBuilder.nonNullable.group(
    {
      firstname: ['', Validators.required],
      lastname: ['', Validators.required],
      gender: this.formBuilder.nonNullable.control<Gender | null>(null, Validators.required),
      language: this.formBuilder.nonNullable.control<Language | null>(
        DEFAULT_LANGUAGE,
        Validators.required,
      ),
      mobileNumber: ['', [Validators.required, Validators.pattern(/^\d+$/)]],
      taxIdNumber: [
        '',
        [
          Validators.required,
          Validators.pattern(/^[A-Za-z]{6}\d{2}[A-Za-z]\d{2}[A-Za-z]\d{3}[A-Za-z]$/),
        ],
      ],
      email: ['', [Validators.required, Validators.email]],
      username: ['', Validators.required],
      password: ['', Validators.required],
      passwordConfirmation: ['', Validators.required],
      roleIds: this.formBuilder.nonNullable.control<UUID[]>([]),
      enabled: [false],
    },
    { validators: passwordsMatch },
  );
  private initialFormValue = this.currentFormValue();
  protected readonly enabled = toSignal(this.userForm.controls.enabled.valueChanges, {
    initialValue: this.userForm.controls.enabled.value,
  });
  private readonly selectedRoleIds = toSignal(this.userForm.controls.roleIds.valueChanges, {
    initialValue: this.userForm.controls.roleIds.value,
  });

  protected readonly fullName = computed(() => {
    const user = this.userEdited();
    return user ? getFullName(user.firstname, user.lastname) : '';
  });
  protected readonly initials = computed(() => {
    const user = this.userEdited();
    return user ? getInitials(user.firstname, user.lastname) : '';
  });
  protected readonly roleOptions = computed(() =>
    this.roles().map((role) => ({ ...role, label: getRoleName(role, this.currentLang()) })),
  );
  protected readonly selectedRolesCount = computed(() => this.selectedRoleIds().length);

  constructor() {
    if (!this.canAssignRoles) {
      this.loadEditedUser();
      return;
    }

    this.userService
      .getAssignableRoles()
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: (roles) => {
          if (roles?.length) {
            this.roles.set(roles);
          }

          this.loadEditedUser();
        },
        error: () => this.loading.set(false),
      });
  }

  protected onCancelClick() {
    if (this.currentFormValue() === this.initialFormValue) {
      this.ref.close();
      return;
    }

    this.confirmDialog.confirm(
      'modules.user-management.pages.user-form.confirmation-cancel-dialog.title',
      'modules.user-management.pages.user-form.confirmation-cancel-dialog.message',
      () => this.ref.close(),
    );
  }

  protected errorOf(field: keyof typeof this.userForm.controls): string | null {
    const control = this.userForm.controls[field];
    if (!control.touched) {
      return null;
    }

    if (control.hasError('required')) {
      return `${ERRORS}.required`;
    }

    if (control.hasError('email')) {
      return `${ERRORS}.email`;
    }

    if (control.hasError('pattern')) {
      return PATTERN_ERRORS[field] ?? null;
    }

    if (field === 'passwordConfirmation' && this.userForm.hasError('passwordMismatch')) {
      return `${ERRORS}.password-mismatch`;
    }

    return null;
  }

  protected onResetPasswordClick() {
    this.passwordReset.resetPassword(this.userEdited()!.id);
  }

  protected onSaveClick() {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      return;
    }

    const value = this.userForm.getRawValue();
    const userReq = toUserRequest(value);
    const userEdited = this.userEdited();
    const request = userEdited
      ? this.userService.updateUser(userEdited.id, userReq)
      : this.userService.createUser({
          ...userReq,
          password: value.password,
        } satisfies UserCreateRequest);

    this.saving.set(true);
    request.subscribe({
      next: (user) => this.ref.close(user),
      error: () => this.saving.set(false),
    });
  }

  private loadEditedUser() {
    if (this.config.data?.userId) {
      this.loadUser(this.config.data.userId);
      return;
    }

    this.loading.set(false);
  }

  private loadUser(userId: UUID) {
    this.userService
      .getUserById(userId)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: (user) => {
          this.userEdited.set(user);
          this.userForm.patchValue(toUserFormValue(user));
          this.userForm.controls.password.disable();
          this.userForm.controls.passwordConfirmation.disable();
          this.initialFormValue = this.currentFormValue();
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  private currentFormValue(): string {
    return formSnapshot(this.userForm.getRawValue(), ['roleIds']);
  }
}
