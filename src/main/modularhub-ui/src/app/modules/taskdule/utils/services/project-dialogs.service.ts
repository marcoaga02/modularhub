import { inject, Injectable } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { MessageService } from 'primeng/api';
import { DialogService, DynamicDialogRef } from 'primeng/dynamicdialog';
import { EMPTY, filter, Observable, tap } from 'rxjs';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import {
  ProjectDeleteComponent,
  ProjectDeleteConfig,
} from 'app/modules/taskdule/pages/project-delete/project-delete.component';
import {
  ProjectFormComponent,
  ProjectFormConfig,
} from 'app/modules/taskdule/pages/project-form/project-form.component';

/**
 * Opens the dialogs that create, edit and delete a project. The returned project is emitted, after
 * the success message, only when the dialog is confirmed.
 */
@Injectable({
  providedIn: 'root',
})
export class ProjectDialogsService {
  private readonly dialogService = inject(DialogService);
  private readonly translateService = inject(TranslateService);
  private readonly messageService = inject(MessageService);

  create(): Observable<ProjectResponse> {
    return this.openForm({}, 'creation-message');
  }

  edit(project: ProjectResponse): Observable<ProjectResponse> {
    return this.openForm({ project }, 'edit-message');
  }

  delete(project: ProjectResponse): Observable<ProjectResponse> {
    const ref = this.dialogService.open<ProjectDeleteComponent, ProjectDeleteConfig>(
      ProjectDeleteComponent,
      { ...FORM_DIALOG_CONFIG, width: '32rem', data: { project } },
    );
    return this.confirmed(ref, 'delete-message');
  }

  private openForm(data: ProjectFormConfig, messageKey: string) {
    const ref = this.dialogService.open<ProjectFormComponent, ProjectFormConfig>(
      ProjectFormComponent,
      { ...FORM_DIALOG_CONFIG, width: '40rem', data },
    );
    return this.confirmed(ref, messageKey);
  }

  private confirmed(ref: DynamicDialogRef | null, messageKey: string): Observable<ProjectResponse> {
    const closed: Observable<ProjectResponse | undefined> = ref?.onClose ?? EMPTY;
    return closed.pipe(
      filter((project) => !!project),
      tap(() =>
        this.messageService.add({
          severity: 'success',
          detail: this.translateService.instant(
            `modules.taskdule.pages.project-list.${messageKey}`,
          ),
        }),
      ),
    );
  }
}
