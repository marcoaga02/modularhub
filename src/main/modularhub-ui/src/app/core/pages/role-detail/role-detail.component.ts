import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Select } from 'primeng/select';
import { Tag } from 'primeng/tag';
import {
  PermissionGroup,
  RoleCreateRequest,
  RoleResponse,
  RoleUpdateRequest,
} from 'app/core/api/generated';
import { RoleService } from 'app/core/api/services/role.service';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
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
    SectionTitleComponent,
    TemplateItemDirective,
  ],
  templateUrl: './role-detail.component.html',
  host: { class: 'flex min-w-0 flex-1 flex-col rounded-xl border bg-content' },
})
export class RoleDetailComponent {
  readonly role = input.required<RoleItem | null>();
  readonly catalog = input.required<PermissionGroup[]>();
  readonly saved = output<RoleResponse>();
  readonly cancelled = output<void>();

  private readonly formBuilder = inject(FormBuilder);
  private readonly roleService = inject(RoleService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly translateService = inject(TranslateService);
  private readonly currentLang = injectCurrentLang();

  protected readonly maxLengths = MAX_LENGTHS;
  protected readonly getNameInitials = getNameInitials;
  protected readonly adminRoleCode = ADMIN_ROLE_CODE;
  protected readonly saving = signal(false);
  protected readonly readOnly = computed(() => this.role()?.system ?? false);

  protected readonly roleForm = this.formBuilder.nonNullable.group({
    namespace: ['', Validators.required],
    translations: this.createTranslationsGroup(),
    permissions: [[] as string[]],
  });

  private readonly selectedPermissions = toSignal(this.roleForm.controls.permissions.valueChanges, {
    initialValue: this.roleForm.controls.permissions.value,
  });

  private readonly selectedNamespace = toSignal(this.roleForm.controls.namespace.valueChanges, {
    initialValue: this.roleForm.controls.namespace.value,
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

  protected readonly visibleGroups = computed(() => {
    if (this.role()?.code === ADMIN_ROLE_CODE) {
      return this.catalog();
    }

    const scope = this.scope();
    return scope ? [scope] : [];
  });

  protected readonly languages = computed(() => {
    const language = this.currentLang();
    return [...LANGUAGES].sort((a, b) => Number(b === language) - Number(a === language));
  });

  protected readonly totalPermissions = computed(() =>
    this.visibleGroups().reduce((total, group) => total + group.permissions.length, 0),
  );

  protected readonly selectedCounts = computed(() => {
    const selected = new Set(this.selectedPermissions());
    return Object.fromEntries(
      this.visibleGroups().map((group) => [
        group.namespace,
        group.permissions.filter((permission) => selected.has(permission)).length,
      ]),
    );
  });

  protected readonly totalSelected = computed(() =>
    Object.values(this.selectedCounts()).reduce((total, count) => total + count, 0),
  );

  private initialValue = this.currentValue();
  private readonly syncForm = effect(() => this.fillForm(this.role()));

  hasChanges(): boolean {
    return this.currentValue() !== this.initialValue;
  }

  protected isNameMissing(language: string): boolean {
    const control = this.roleForm.controls.translations.controls[language].controls.name;
    return control.touched && control.hasError('required');
  }

  protected isScopeMissing(): boolean {
    const control = this.roleForm.controls.namespace;
    return control.touched && control.hasError('required');
  }

  protected onScopeChange() {
    const control = this.roleForm.controls.permissions;
    control.setValue([]);
    control.markAsDirty();
  }

  protected onToggleGroupClick(group: PermissionGroup) {
    const control = this.roleForm.controls.permissions;
    const others = control.value.filter((permission) => !group.permissions.includes(permission));
    const allSelected = this.selectedCounts()[group.namespace] === group.permissions.length;
    control.setValue(allSelected ? others : [...others, ...group.permissions]);
    control.markAsDirty();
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

    const { namespace, translations, permissions } = this.roleForm.getRawValue();
    const request: RoleUpdateRequest = {
      translations: LANGUAGES.map((language) => ({ language, ...translations[language] })),
      permissions,
    };

    const role = this.role();
    const save$ = role
      ? this.roleService.updateRole(role.id, request)
      : this.roleService.createRole({ ...request, namespace } satisfies RoleCreateRequest);

    this.saving.set(true);
    save$.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.saved.emit(saved);
      },
      error: () => this.saving.set(false),
    });
  }

  private discardChanges() {
    const role = this.role();
    if (role) {
      this.fillForm(role);
    } else {
      this.cancelled.emit();
    }
  }

  private currentValue(): string {
    return formSnapshot(this.roleForm.getRawValue(), ['permissions']);
  }

  private fillForm(role: RoleItem | null) {
    if (!role) {
      this.roleForm.reset();
      this.roleForm.enable();
      this.initialValue = this.currentValue();
      return;
    }

    this.roleForm.reset({
      namespace: role.namespace,
      translations: Object.fromEntries(
        role.translations.map((t) => [
          t.language,
          { name: t.name, description: t.description ?? '' },
        ]),
      ),
      permissions: role.permissions,
    });
    if (role.system) {
      this.roleForm.disable();
    } else {
      this.roleForm.enable();
      this.roleForm.controls.namespace.disable();
    }
    this.initialValue = this.currentValue();
  }

  private createTranslationsGroup() {
    return this.formBuilder.group(
      Object.fromEntries(LANGUAGES.map((language) => [language, this.createTranslationGroup()])),
    );
  }

  private createTranslationGroup() {
    return this.formBuilder.nonNullable.group({
      name: ['', [Validators.required, Validators.maxLength(MAX_LENGTHS.name)]],
      description: ['', Validators.maxLength(MAX_LENGTHS.description)],
    });
  }
}
