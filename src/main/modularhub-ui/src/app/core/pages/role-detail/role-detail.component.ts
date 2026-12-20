import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { map } from 'rxjs';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Select } from 'primeng/select';
import { Tag } from 'primeng/tag';
import { Tooltip } from 'primeng/tooltip';
import { PermissionGroup, RoleCreateRequest, RoleResponse } from 'app/core/api/generated';
import { RoleService } from 'app/core/api/services/role.service';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import {
  deleteBlockedReason,
  languagesCurrentFirst,
  summarizeSelection,
  toggleGroup,
  toRoleFormValue,
  toRoleRequest,
  visibleGroups,
} from 'app/core/pages/role-detail/role-detail.utils';
import { LANGUAGES } from 'app/core/utils/constants/languages';
import { ADMIN_ROLE_CODE } from 'app/core/utils/constants/roles';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { formSnapshot } from 'app/core/utils/functions/form.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { RoleItem } from 'app/core/utils/functions/role-name.utils';
import { getNameInitials } from 'app/core/utils/functions/text.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

const MAX_LENGTHS = {
  name: 60,
  description: 500,
};

@Component({
  selector: 'app-role-detail',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Avatar,
    Button,
    Checkbox,
    InputText,
    Message,
    Select,
    Tag,
    Tooltip,
    SectionTitleComponent,
    TemplateItemDirective,
  ],
  templateUrl: './role-detail.component.html',
  host: { class: 'flex min-w-128 flex-1 flex-col rounded-xl border bg-content' },
})
export class RoleDetailComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly roleService = inject(RoleService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly translateService = inject(TranslateService);
  private readonly currentLang = injectCurrentLang();

  readonly role = input.required<RoleItem | null>();
  readonly catalog = input.required<PermissionGroup[]>();
  readonly saved = output<RoleResponse>();
  readonly cancelled = output<void>();
  readonly deleted = output<RoleItem>();

  protected readonly maxLengths = MAX_LENGTHS;
  protected readonly adminRoleCode = ADMIN_ROLE_CODE;
  protected readonly getNameInitials = getNameInitials;

  protected readonly saving = signal(false);
  protected readonly deleting = signal(false);
  protected readonly roleForm = this.formBuilder.nonNullable.group({
    namespace: ['', Validators.required],
    translations: this.createTranslationsGroup(),
    permissions: [[] as string[]],
  });
  private readonly initialValue = signal(this.currentValue());
  private readonly formValue = toSignal(
    this.roleForm.valueChanges.pipe(map(() => this.currentValue())),
    { initialValue: this.initialValue() },
  );
  private readonly selectedNamespace = toSignal(this.roleForm.controls.namespace.valueChanges, {
    initialValue: this.roleForm.controls.namespace.value,
  });
  private readonly selectedPermissions = toSignal(this.roleForm.controls.permissions.valueChanges, {
    initialValue: this.roleForm.controls.permissions.value,
  });

  protected readonly readOnly = computed(() => this.role()?.system ?? false);
  protected readonly deleteReason = computed(() => {
    const role = this.role();
    return role ? deleteBlockedReason(role) : undefined;
  });
  protected readonly scopeOptions = computed(() => {
    this.currentLang();
    return this.catalog().map((group) => ({
      ...group,
      label: this.translateService.instant(`permissions.providers.${group.namespace}`) as string,
    }));
  });
  protected readonly scope = computed(
    () => this.catalog().find((group) => group.namespace === this.selectedNamespace()) ?? null,
  );
  protected readonly languages = computed(() =>
    languagesCurrentFirst(LANGUAGES, this.currentLang()),
  );
  protected readonly visibleGroups = computed(() =>
    visibleGroups(this.catalog(), this.role(), this.selectedNamespace()),
  );
  protected readonly selection = computed(() =>
    summarizeSelection(this.visibleGroups(), this.selectedPermissions()),
  );

  /**
   * Whether the form differs from the role it was filled with. The order of the permissions does
   * not count.
   */
  readonly hasChanges = computed(() => this.formValue() !== this.initialValue());

  constructor() {
    effect(() => this.fillForm(this.role()));
  }

  protected isScopeMissing(): boolean {
    const control = this.roleForm.controls.namespace;
    return control.touched && control.hasError('required');
  }

  protected onScopeChange() {
    const control = this.roleForm.controls.permissions;
    control.setValue([]);
  }

  protected isTextMissing(language: string, field: 'name' | 'description'): boolean {
    const control = this.roleForm.controls.translations.controls[language].controls[field];
    return control.touched && control.hasError('required');
  }

  protected onToggleGroupClick(group: PermissionGroup) {
    const control = this.roleForm.controls.permissions;
    control.setValue(toggleGroup(control.value, group));
  }

  protected onCancelClick() {
    if (this.hasChanges()) {
      this.confirmDialog.confirmDiscardChanges(() => this.discardChanges());
    } else {
      this.discardChanges();
    }
  }

  protected onSaveClick() {
    if (this.roleForm.invalid) {
      this.roleForm.markAllAsTouched();
      return;
    }

    const value = this.roleForm.getRawValue();
    const request = toRoleRequest(value);
    const role = this.role();
    const save$ = role
      ? this.roleService.updateRole(role.id, request)
      : this.roleService.createRole({
          ...request,
          namespace: value.namespace,
        } satisfies RoleCreateRequest);

    this.saving.set(true);
    save$.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.saved.emit(saved);
      },
      error: () => this.saving.set(false),
    });
  }

  protected onDeleteClick(role: RoleItem) {
    this.confirmDialog.confirm(
      'core.pages.role-detail.delete.title',
      'core.pages.role-detail.delete.message',
      () => {
        this.deleting.set(true);
        this.roleService.deleteRole(role.id).subscribe({
          next: () => {
            this.deleting.set(false);
            this.deleted.emit(role);
          },
          error: () => this.deleting.set(false),
        });
      },
    );
  }

  private discardChanges() {
    const role = this.role();
    if (role) {
      this.fillForm(role);
    } else {
      this.cancelled.emit();
    }
  }

  private fillForm(role: RoleItem | null) {
    if (!role) {
      this.roleForm.reset();
      this.roleForm.enable();
    } else {
      this.roleForm.reset(toRoleFormValue(role));
      if (role.system) {
        this.roleForm.disable();
      } else {
        this.roleForm.enable();
        this.roleForm.controls.namespace.disable();
      }
    }
    this.initialValue.set(this.currentValue());
  }

  private currentValue(): string {
    return formSnapshot(this.roleForm.getRawValue(), ['permissions']);
  }

  private createTranslationsGroup() {
    return this.formBuilder.group(
      Object.fromEntries(LANGUAGES.map((language) => [language, this.createTranslationGroup()])),
    );
  }

  private createTranslationGroup() {
    return this.formBuilder.nonNullable.group({
      name: ['', [Validators.required, Validators.maxLength(MAX_LENGTHS.name)]],
      description: ['', [Validators.required, Validators.maxLength(MAX_LENGTHS.description)]],
    });
  }
}
