import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { ProgressSpinner } from 'primeng/progressspinner';
import { retry } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import {
  ProjectMemberCandidateResponse,
  ProjectResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectRoleOptionsComponent } from 'app/modules/taskdule/pages/project-role-options/project-role-options.component';
import { filterPeople } from 'app/modules/taskdule/utils/functions/people.utils';

export interface ProjectMemberAddConfig {
  project: ProjectResponse;
}

@Component({
  selector: 'app-project-member-add',
  imports: [
    FormsModule,
    ReactiveFormsModule,
    TranslatePipe,
    Avatar,
    Button,
    Checkbox,
    IconField,
    InputIcon,
    InputText,
    Message,
    ProgressSpinner,
    ProjectRoleOptionsComponent,
  ],
  templateUrl: './project-member-add.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class ProjectMemberAddComponent {
  private readonly config =
    inject<DynamicDialogConfig<ProjectMemberAddConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly projectMemberService = inject(ProjectMemberService);

  protected readonly project = this.config.data!.project;
  protected readonly getFullName = getFullName;
  protected readonly getInitials = getInitials;
  protected readonly membersForm = inject(FormBuilder).nonNullable.group({
    userIds: [[] as UUID[], Validators.required],
    roleId: [null as UUID | null, Validators.required],
  });

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly candidates = signal<ProjectMemberCandidateResponse[] | null>(null);
  protected readonly searchText = signal('');

  protected readonly shownCandidates = computed(() =>
    filterPeople(this.candidates() ?? [], this.searchText()),
  );

  constructor() {
    this.projectMemberService
      .getCandidates(this.project.id)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }), takeUntilDestroyed())
      .subscribe({
        next: (candidates) => {
          this.candidates.set(candidates);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  protected onCancelClick() {
    this.ref.close();
  }

  protected onAddClick() {
    if (this.membersForm.invalid) {
      this.membersForm.markAllAsTouched();
      return;
    }

    const { userIds, roleId } = this.membersForm.getRawValue();
    this.saving.set(true);
    this.projectMemberService.addMembers(this.project.id, { userIds, roleId: roleId! }).subscribe({
      next: (added) => this.ref.close(added),
      error: () => this.saving.set(false),
    });
  }
}
