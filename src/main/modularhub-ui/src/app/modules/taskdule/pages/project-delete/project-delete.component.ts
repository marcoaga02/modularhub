import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Tooltip } from 'primeng/tooltip';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { matchesProjectName } from 'app/modules/taskdule/pages/project-delete/project-delete.utils';

export interface ProjectDeleteConfig {
  project: ProjectResponse;
}

@Component({
  selector: 'app-project-delete',
  imports: [FormsModule, TranslatePipe, Button, InputText, Message, Tooltip],
  templateUrl: './project-delete.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class ProjectDeleteComponent {
  private readonly config = inject<DynamicDialogConfig<ProjectDeleteConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly projectService = inject(ProjectService);

  protected readonly project = this.config.data!.project;

  protected readonly typedName = signal('');
  protected readonly deleting = signal(false);

  protected readonly confirmed = computed(() =>
    matchesProjectName(this.typedName(), this.project.name),
  );

  protected onCancelClick() {
    this.ref.close();
  }

  protected onDeleteClick() {
    this.deleting.set(true);
    this.projectService.deleteProject(this.project.id).subscribe({
      next: () => this.ref.close(this.project),
      error: () => this.deleting.set(false),
    });
  }
}
