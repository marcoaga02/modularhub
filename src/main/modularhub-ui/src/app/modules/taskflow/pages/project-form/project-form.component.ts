import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogRef } from 'primeng/dynamicdialog';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Textarea } from 'primeng/textarea';
import { map } from 'rxjs';
import { ProjectService } from 'app/modules/taskflow/api/services/project.service';
import {
  PROJECT_CODE_MAX_LENGTH,
  projectCodeValidator,
  suggestProjectCode,
  toProjectCode,
  toProjectCreateRequest,
} from 'app/modules/taskflow/pages/project-form/project-form.utils';

const ERRORS = 'modules.taskflow.pages.project-form.errors';

@Component({
  selector: 'app-project-form',
  imports: [ReactiveFormsModule, TranslatePipe, Button, InputText, Message, Textarea],
  templateUrl: './project-form.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class ProjectFormComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly ref = inject(DynamicDialogRef);
  private readonly projectService = inject(ProjectService);

  protected readonly nameMaxLength = 100;
  protected readonly codeMaxLength = PROJECT_CODE_MAX_LENGTH;
  protected readonly descriptionMaxLength = 500;

  protected readonly saving = signal(false);
  protected readonly projectForm = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.pattern(/\S/)]],
    code: ['', [Validators.required, projectCodeValidator]],
    description: [''],
  });
  protected readonly code = toSignal(this.projectForm.controls.code.valueChanges, {
    initialValue: '',
  });
  protected readonly codeValid = toSignal(
    this.projectForm.controls.code.statusChanges.pipe(map((status) => status === 'VALID')),
    { initialValue: false },
  );
  protected readonly descriptionLength = toSignal(
    this.projectForm.controls.description.valueChanges.pipe(map((text) => text.length)),
    { initialValue: 0 },
  );

  constructor() {
    const { name, code } = this.projectForm.controls;

    name.valueChanges.pipe(takeUntilDestroyed()).subscribe((value) => {
      if (!code.dirty) {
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

    this.saving.set(true);
    this.projectService
      .createProject(toProjectCreateRequest(this.projectForm.getRawValue()))
      .subscribe({
        next: (project) => this.ref.close(project),
        error: () => this.saving.set(false),
      });
  }
}
