import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { Tooltip } from 'primeng/tooltip';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { ProjectMemberResponse, ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectRoleOptionsComponent } from 'app/modules/taskdule/pages/project-role-options/project-role-options.component';

export interface ProjectMemberRoleConfig {
  project: ProjectResponse;
  member: ProjectMemberResponse;
}

@Component({
  selector: 'app-project-member-role',
  imports: [TranslatePipe, Avatar, Button, Tooltip, ProjectRoleOptionsComponent],
  templateUrl: './project-member-role.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class ProjectMemberRoleComponent {
  private readonly config =
    inject<DynamicDialogConfig<ProjectMemberRoleConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly projectMemberService = inject(ProjectMemberService);

  protected readonly project = this.config.data!.project;
  protected readonly member = this.config.data!.member;
  protected readonly fullName = getFullName(this.member.firstname, this.member.lastname);
  protected readonly initials = getInitials(this.member.firstname, this.member.lastname);
  protected readonly roleControl = inject(FormBuilder).nonNullable.control(this.member.role.id);

  protected readonly saving = signal(false);
  private readonly roleId = toSignal(this.roleControl.valueChanges, {
    initialValue: this.member.role.id,
  });

  protected readonly hasChanges = computed(() => this.roleId() !== this.member.role.id);

  protected onCancelClick() {
    this.ref.close();
  }

  protected onSaveClick() {
    this.saving.set(true);
    this.projectMemberService
      .updateRole(this.project.id, this.member.userId, this.roleId())
      .subscribe({
        next: (updated) => this.ref.close(updated),
        error: () => this.saving.set(false),
      });
  }
}
