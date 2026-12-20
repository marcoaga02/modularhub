import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { MessageService } from 'primeng/api';
import { Badge } from 'primeng/badge';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Paginator, PaginatorState } from 'primeng/paginator';
import { ProgressSpinner } from 'primeng/progressspinner';
import { debounceTime, retry, Subject } from 'rxjs';
import { HttpHeader } from 'app/core/api/http-header';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { offsetAfterRemoval } from 'app/core/utils/functions/pagination.utils';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectCriteria } from 'app/modules/taskdule/api/project-criteria';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { ProjectCardComponent } from 'app/modules/taskdule/pages/project-card/project-card.component';
import {
  ProjectDeleteComponent,
  ProjectDeleteConfig,
} from 'app/modules/taskdule/pages/project-delete/project-delete.component';
import {
  ProjectFormComponent,
  ProjectFormConfig,
} from 'app/modules/taskdule/pages/project-form/project-form.component';
import { DEFAULT_WORKFLOW_URL } from 'app/modules/taskdule/taskdule.routes';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

@Component({
  selector: 'app-project-list',
  imports: [
    FormsModule,
    RouterLink,
    TranslatePipe,
    Badge,
    Button,
    IconField,
    InputIcon,
    InputText,
    Paginator,
    ProgressSpinner,
    ProjectCardComponent,
    EmptyStateComponent,
  ],
  templateUrl: './project-list.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class ProjectListComponent {
  private readonly dialogService = inject(DialogService);
  private readonly translateService = inject(TranslateService);
  private readonly messageService = inject(MessageService);
  private readonly projectService = inject(ProjectService);
  private readonly accountService = inject(AccountService);

  protected readonly loading = signal(true);
  protected readonly projects = signal<ProjectResponse[]>([]);
  protected readonly totalRecords = signal(0);
  protected readonly first = signal(0);
  protected readonly criteria = new ProjectCriteria(0, 12);
  protected readonly defaultWorkflowUrl = DEFAULT_WORKFLOW_URL;
  protected readonly filterSubject = new Subject<void>();

  protected readonly isEmpty = computed(() => !this.loading() && this.totalRecords() === 0);
  protected readonly canCreate = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.PROJECT_CREATE),
  );
  protected readonly canManageDefaultWorkflow = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE),
  );

  constructor() {
    this.filterSubject
      .pipe(debounceTime(200), takeUntilDestroyed())
      .subscribe(() => this.loadFirstPage());

    this.loadPage();
  }

  protected onAddClick() {
    this.openForm({}, 'creation-message', () => this.loadFirstPage());
  }

  protected onClearFiltersClick() {
    this.criteria.filter.text = '';
    this.loadFirstPage();
  }

  protected onPageChange(event: PaginatorState) {
    this.criteria.offset = event.first ?? 0;
    this.first.set(this.criteria.offset);

    this.loadPage();
  }

  protected onEdit(project: ProjectResponse) {
    this.openForm({ project }, 'edit-message', () => this.loadPage());
  }

  protected onRemove(project: ProjectResponse) {
    this.dialogService
      .open<ProjectDeleteComponent, ProjectDeleteConfig>(ProjectDeleteComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '32rem',
        data: { project },
      })
      ?.onClose.subscribe((deleted: ProjectResponse | undefined) => {
        if (deleted) {
          this.showSuccess('delete-message');
          this.loadPageAfterRemoval();
        }
      });
  }

  private openForm(data: ProjectFormConfig, messageKey: string, reload: () => void) {
    this.dialogService
      .open<ProjectFormComponent, ProjectFormConfig>(ProjectFormComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '40rem',
        data,
      })
      ?.onClose.subscribe((saved: ProjectResponse | undefined) => {
        if (saved) {
          this.showSuccess(messageKey);
          reload();
        }
      });
  }

  private showSuccess(messageKey: string) {
    this.messageService.add({
      severity: 'success',
      detail: this.translateService.instant(`modules.taskdule.pages.project-list.${messageKey}`),
    });
  }

  private loadPage() {
    this.loading.set(true);

    this.projectService
      .getProjects(this.criteria)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: (response) => {
          this.projects.set(response.body ?? []);
          this.totalRecords.set(Number(response.headers.get(HttpHeader.TotalCount)));
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  private loadFirstPage() {
    this.criteria.offset = 0;
    this.first.set(0);

    this.loadPage();
  }

  private loadPageAfterRemoval() {
    this.criteria.offset = offsetAfterRemoval(
      this.criteria.offset,
      this.criteria.limit,
      this.projects().length,
    );
    this.first.set(this.criteria.offset);

    this.loadPage();
  }
}
