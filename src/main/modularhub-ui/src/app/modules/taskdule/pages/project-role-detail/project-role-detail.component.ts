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
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Message } from 'primeng/message';
import { Tooltip } from 'primeng/tooltip';
import { map } from 'rxjs';
import { PermissionGroup } from 'app/core/api/generated';
import { RolePermissionsComponent } from 'app/core/components/role-permissions/role-permissions.component';
import { RoleTextsComponent } from 'app/core/components/role-texts/role-texts.component';
import { createRoleTextsGroup } from 'app/core/components/role-texts/role-texts.utils';
import { formSnapshot, scrollToFirstInvalid } from 'app/core/utils/functions/form.utils';
import { getNameInitials } from 'app/core/utils/functions/text.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { ProjectPermission, ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import {
  ProjectRoleItem,
  toProjectRoleFormValue,
  toProjectRoleRequest,
} from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.utils';

const PERMISSION_GROUPS: PermissionGroup[] = [
  { namespace: 'PROJECT', icon: 'pi pi-folder', permissions: Object.values(ProjectPermission) },
];

@Component({
  selector: 'app-project-role-detail',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Avatar,
    Button,
    Message,
    Tooltip,
    RolePermissionsComponent,
    RoleTextsComponent,
  ],
  templateUrl: './project-role-detail.component.html',
  host: { class: 'flex min-w-128 flex-1 flex-col rounded-xl border bg-content' },
})
export class ProjectRoleDetailComponent {
  private readonly formBuilder = inject(FormBuilder).nonNullable;
  private readonly projectRoleService = inject(ProjectRoleService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly role = input.required<ProjectRoleItem | null>();
  readonly saved = output<ProjectRoleResponse>();
  readonly cancelled = output<void>();
  readonly deleted = output<ProjectRoleItem>();

  protected readonly permissionGroups = PERMISSION_GROUPS;
  protected readonly getNameInitials = getNameInitials;

  protected readonly saving = signal(false);
  protected readonly deleting = signal(false);
  protected readonly roleForm = this.formBuilder.group({
    translations: createRoleTextsGroup(this.formBuilder),
    permissions: [[] as string[], Validators.required],
  });
  private readonly initialValue = signal(this.currentValue());
  private readonly formValue = toSignal(
    this.roleForm.valueChanges.pipe(map(() => this.currentValue())),
    { initialValue: this.initialValue() },
  );

  protected readonly readOnly = computed(() => this.role()?.system ?? false);

  /**
   * Whether the form differs from the role it was filled with. The order of the permissions does
   * not count.
   */
  readonly hasChanges = computed(() => this.formValue() !== this.initialValue());

  constructor() {
    effect(() => this.fillForm(this.role()));
  }

  protected onDeleteClick(role: ProjectRoleItem) {
    this.confirmDialog.confirm(
      'modules.taskdule.pages.project-role-detail.delete.title',
      'modules.taskdule.pages.project-role-detail.delete.message',
      () => {
        this.deleting.set(true);
        this.projectRoleService.deleteRole(role.id).subscribe({
          next: () => {
            this.deleting.set(false);
            this.deleted.emit(role);
          },
          error: () => this.deleting.set(false),
        });
      },
    );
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

    const request = toProjectRoleRequest(this.roleForm.getRawValue());
    const role = this.role();
    const save$ = role
      ? this.projectRoleService.updateRole(role.id, request)
      : this.projectRoleService.createRole(request);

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

  private fillForm(role: ProjectRoleItem | null) {
    this.roleForm.reset(role ? toProjectRoleFormValue(role) : undefined);
    if (role?.system) {
      this.roleForm.disable();
    } else {
      this.roleForm.enable();
    }
    this.initialValue.set(this.currentValue());
  }

  private currentValue(): string {
    return formSnapshot(this.roleForm.getRawValue(), ['permissions']);
  }
}
