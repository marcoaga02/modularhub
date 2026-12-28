import { Component, inject, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { UUID } from 'app/core/api/models/uuid';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { ProjectMemberResponse } from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';

export interface ProjectMemberRemoveConfig {
  projectId: UUID;
  member: ProjectMemberResponse;
  isCurrentUser: boolean;
  keepsAccess: boolean;
}

@Component({
  selector: 'app-project-member-remove',
  imports: [TranslatePipe, Avatar, Button],
  templateUrl: './project-member-remove.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class ProjectMemberRemoveComponent {
  private readonly config =
    inject<DynamicDialogConfig<ProjectMemberRemoveConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly projectMemberService = inject(ProjectMemberService);

  private readonly member = this.config.data!.member;
  protected readonly keepsAccess = this.config.data!.keepsAccess;
  protected readonly fullName = getFullName(this.member.firstname, this.member.lastname);
  protected readonly initials = getInitials(this.member.firstname, this.member.lastname);
  protected readonly textKey = `modules.taskdule.pages.project-member-remove.${
    this.config.data!.isCurrentUser ? 'current-user' : 'other'
  }`;

  protected readonly removing = signal(false);

  protected onCancelClick() {
    this.ref.close();
  }

  protected onRemoveClick() {
    this.removing.set(true);
    this.projectMemberService
      .removeMember(this.config.data!.projectId, this.member.userId)
      .subscribe({
        next: () => this.ref.close(this.member),
        error: () => this.removing.set(false),
      });
  }
}
