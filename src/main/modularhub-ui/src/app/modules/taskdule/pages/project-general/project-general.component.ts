import { Component, inject, linkedSignal, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { map } from 'rxjs';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { ProjectResponse, ProjectUpdateRequest } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { ProjectSummaryComponent } from 'app/modules/taskdule/pages/project-summary/project-summary.component';
import { ProjectTaskKeysComponent } from 'app/modules/taskdule/pages/project-task-keys/project-task-keys.component';
import { TextEditorComponent } from 'app/modules/taskdule/pages/text-editor/text-editor.component';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/routing/urls';
import {
  PROJECT_DESCRIPTION_MAX_LENGTH,
  PROJECT_NAME_MAX_LENGTH,
} from 'app/modules/taskdule/utils/constants/project-limits';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';

@Component({
  selector: 'app-project-general',
  imports: [
    TranslatePipe,
    Button,
    Tooltip,
    ClickToEditDirective,
    EmptyStateComponent,
    SectionTitleComponent,
    ProjectSummaryComponent,
    ProjectTaskKeysComponent,
    TextEditorComponent,
  ],
  templateUrl: './project-general.component.html',
  host: {
    class: 'flex h-full flex-col gap-4',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class ProjectGeneralComponent implements HasUnsavedChanges {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly projectDialogs = inject(ProjectDialogsService);
  private readonly projectService = inject(ProjectService);

  protected readonly nameMaxLength = PROJECT_NAME_MAX_LENGTH;
  protected readonly descriptionMaxLength = PROJECT_DESCRIPTION_MAX_LENGTH;

  private readonly editor = viewChild(TextEditorComponent);

  private readonly routeProject = toSignal(
    this.route.data.pipe(map((data): ProjectResponse => data['project'])),
    { requireSync: true },
  );
  protected readonly editing = signal<'name' | 'description' | null>(null);
  protected readonly saving = signal(false);

  protected readonly project = linkedSignal(() => this.routeProject());

  hasUnsavedChanges(): boolean {
    return this.editing() !== null && !!this.editor()?.hasChanges();
  }

  protected onEdit(field: 'name' | 'description') {
    if (this.saving()) {
      return;
    }
    this.confirmDialog.confirmLeave(this.hasUnsavedChanges(), () => this.editing.set(field));
  }

  protected onNameSave(name: string) {
    this.saveProject({ name, description: this.project().description });
  }

  protected onDescriptionSave(description: string) {
    this.saveProject({ name: this.project().name, description: description || undefined });
  }

  protected onDeleteClick() {
    this.projectDialogs.delete(this.project()).subscribe(() => {
      this.editing.set(null);
      void this.router.navigateByUrl(PROJECT_LIST_URL);
    });
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  private saveProject(request: ProjectUpdateRequest) {
    this.saving.set(true);
    this.projectService.updateProject(this.project().id, request).subscribe({
      next: (project) => {
        this.saving.set(false);
        this.project.set(project);
        this.editing.set(null);
        void this.router.navigate([], {
          relativeTo: this.route,
          onSameUrlNavigation: 'reload',
        });
      },
      error: () => this.saving.set(false),
    });
  }
}
