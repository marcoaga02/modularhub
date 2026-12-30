import {
  Component,
  computed,
  effect,
  ElementRef,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { map } from 'rxjs';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Message } from 'primeng/message';
import { Select } from 'primeng/select';
import { Tag } from 'primeng/tag';
import { Tooltip } from 'primeng/tooltip';
import { PermissionGroup, RoleCreateRequest, RoleResponse } from 'app/core/api/generated';
import { RoleService } from 'app/core/api/services/role.service';
import { RolePermissionsComponent } from 'app/core/components/role-permissions/role-permissions.component';
import { RoleTextsComponent } from 'app/core/components/role-texts/role-texts.component';
import { createRoleTextsGroup } from 'app/core/components/role-texts/role-texts.utils';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import {
  deleteBlockedReason,
  toRoleFormValue,
  toRoleRequest,
  visibleGroups,
} from 'app/core/pages/role-detail/role-detail.utils';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { formSnapshot, scrollToFirstInvalid } from 'app/core/utils/functions/form.utils';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { RoleItem } from 'app/core/utils/functions/role-name.utils';
import { getNameInitials } from 'app/core/utils/functions/text.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

@Component({
  selector: 'app-role-detail',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Avatar,
    Button,
    Message,
    Select,
    Tag,
    Tooltip,
    RolePermissionsComponent,
    RoleTextsComponent,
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
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly translateService = inject(TranslateService);
  private readonly currentLang = injectCurrentLang();

  readonly role = input.required<RoleItem | null>();
  readonly catalog = input.required<PermissionGroup[]>();
  readonly saved = output<RoleResponse>();
  readonly cancelled = output<void>();
  readonly deleted = output<RoleItem>();

  protected readonly getNameInitials = getNameInitials;

  protected readonly saving = signal(false);
  protected readonly deleting = signal(false);
  protected readonly roleForm = this.formBuilder.nonNullable.group({
    namespace: ['', Validators.required],
    translations: createRoleTextsGroup(this.formBuilder.nonNullable),
    permissions: [[] as string[], Validators.required],
  });
  private readonly initialValue = signal(this.currentValue());
  private readonly formValue = toSignal(
    this.roleForm.valueChanges.pipe(map(() => this.currentValue())),
    { initialValue: this.initialValue() },
  );
  private readonly selectedNamespace = toSignal(this.roleForm.controls.namespace.valueChanges, {
    initialValue: this.roleForm.controls.namespace.value,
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
  protected readonly visibleGroups = computed(() =>
    visibleGroups(this.catalog(), this.role(), this.selectedNamespace()),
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
      scrollToFirstInvalid(this.host.nativeElement);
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
}
