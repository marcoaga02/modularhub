import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Textarea } from 'primeng/textarea';
import { map } from 'rxjs';
import { formSnapshot } from 'app/core/utils/functions/form.utils';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import {
  PROJECT_CODE_MAX_LENGTH,
  projectCodeValidator,
  suggestProjectCode,
  toProjectCode,
  toProjectCreateRequest,
  toProjectUpdateRequest,
} from 'app/modules/taskdule/pages/project-form/project-form.utils';
import { ProjectTaskKeysComponent } from 'app/modules/taskdule/pages/project-task-keys/project-task-keys.component';

const ERRORS = 'modules.taskdule.pages.project-form.errors';

export interface ProjectFormConfig {
  project?: ProjectResponse;
}

@Component({
  selector: 'app-project-form',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Button,
    InputText,
    Message,
    Textarea,
    ProjectTaskKeysComponent,
  ],
  templateUrl: './project-form.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class ProjectFormComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly config = inject<DynamicDialogConfig<ProjectFormConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly projectService = inject(ProjectService);

  private readonly project = this.config.data?.project;
  protected readonly isEdit = !!this.project;

  protected readonly nameMaxLength = 100;
  protected readonly codeMaxLength = PROJECT_CODE_MAX_LENGTH;
  protected readonly descriptionMaxLength = 500;

  protected readonly saving = signal(false);
  protected readonly projectForm = this.formBuilder.nonNullable.group({
    name: [this.project?.name ?? '', [Validators.required, Validators.pattern(/\S/)]],
    code: [
      { value: this.project?.code ?? '', disabled: this.isEdit },
      [Validators.required, projectCodeValidator],
    ],
    description: [this.project?.description ?? ''],
  });
  private readonly initialValue = this.currentValue();
  private readonly formValue = toSignal(
    this.projectForm.valueChanges.pipe(map(() => this.currentValue())),
    { initialValue: this.initialValue },
  );
  protected readonly code = toSignal(this.projectForm.controls.code.valueChanges, {
    initialValue: this.projectForm.controls.code.value,
  });
  protected readonly codeValid = toSignal(
    this.projectForm.controls.code.statusChanges.pipe(map((status) => status === 'VALID')),
    { initialValue: false },
  );
  protected readonly descriptionLength = toSignal(
    this.projectForm.controls.description.valueChanges.pipe(map((text) => text.length)),
    { initialValue: this.projectForm.controls.description.value.length },
  );
  protected readonly hasChanges = computed(() => this.formValue() !== this.initialValue);

  constructor() {
    const { name, code } = this.projectForm.controls;

    name.valueChanges.pipe(takeUntilDestroyed()).subscribe((value) => {
      if (!this.isEdit && !code.dirty) {
        code.setValue(suggestProjectCode(value));
      }
    });
    code.valueChanges.pipe(takeUntilDestroyed()).subscribe((value) => {
      const normalized = toProjectCode(value);
      if (normalized !== value) {
        code.setValue(normalized);
      }
    });
  }

  protected onCancelClick() {
    this.ref.close();
  }

  protected errorOf(field: 'name' | 'code'): string | null {
    const control = this.projectForm.controls[field];
    if (!control.touched) {
      return null;
    }

    if (control.hasError('required') || (field === 'name' && control.hasError('pattern'))) {
      return `${ERRORS}.required`;
    }

    const codeError = control.getError('projectCode');
    return codeError ? `${ERRORS}.code.${codeError}` : null;
  }

  protected onSaveClick() {
    if (this.projectForm.invalid) {
      this.projectForm.markAllAsTouched();
      return;
    }

    const value = this.projectForm.getRawValue();
    const save = this.project
      ? this.projectService.updateProject(this.project.id, toProjectUpdateRequest(value))
      : this.projectService.createProject(toProjectCreateRequest(value));

    this.saving.set(true);
    save.subscribe({
      next: (project) => this.ref.close(project),
      error: () => this.saving.set(false),
    });
  }

  private currentValue(): string {
    return formSnapshot(this.projectForm.getRawValue(), []);
  }
}
