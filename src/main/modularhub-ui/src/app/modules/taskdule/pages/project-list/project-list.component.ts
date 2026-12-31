import { HttpResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Paginator, PaginatorState } from 'primeng/paginator';
import { SelectButton } from 'primeng/selectbutton';
import { Skeleton } from 'primeng/skeleton';
import { catchError, debounceTime, EMPTY, Observable, Subject, switchMap, tap } from 'rxjs';
import { HttpHeader } from 'app/core/api/http-header';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { range } from 'app/core/utils/functions/collection.utils';
import { offsetAfterRemoval } from 'app/core/utils/functions/pagination.utils';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { JoinableProjectResponse, ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectCriteria } from 'app/modules/taskdule/api/project-criteria';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { JoinableProjectCardComponent } from 'app/modules/taskdule/pages/joinable-project-card/joinable-project-card.component';
import { ProjectCardComponent } from 'app/modules/taskdule/pages/project-card/project-card.component';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';

type ProjectView = 'mine' | 'others';

const PROJECT_VIEWS: ProjectView[] = ['mine', 'others'];
const SKELETON_CARDS = 6;

@Component({
  selector: 'app-project-list',
  imports: [
    FormsModule,
    TranslatePipe,
    Button,
    IconField,
    InputIcon,
    InputText,
    Paginator,
    SelectButton,
    Skeleton,
    ItemCountComponent,
    LoadErrorComponent,
    JoinableProjectCardComponent,
    ProjectCardComponent,
    EmptyStateComponent,
  ],
  templateUrl: './project-list.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class ProjectListComponent {
  private readonly router = inject(Router);
  private readonly projectDialogs = inject(ProjectDialogsService);
  private readonly projectService = inject(ProjectService);
  private readonly projectMemberService = inject(ProjectMemberService);
  private readonly accountService = inject(AccountService);
  private readonly notifications = inject(NotificationService);

  protected readonly views = PROJECT_VIEWS;
  protected readonly skeletonCards = range(SKELETON_CARDS);

  protected readonly view = signal<ProjectView>('mine');
  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly projects = signal<ProjectResponse[]>([]);
  protected readonly joinableProjects = signal<JoinableProjectResponse[]>([]);
  protected readonly joiningId = signal<UUID | null>(null);
  protected readonly totalRecords = signal(0);
  protected readonly first = signal(0);
  protected readonly criteria = new ProjectCriteria(0, 12);
  protected readonly filterSubject = new Subject<void>();
  private readonly loadSubject = new Subject<void>();

  protected readonly showSkeleton = computed(
    () => this.loading() && !this.projects().length && !this.joinableProjects().length,
  );
  protected readonly isEmpty = computed(
    () => !this.loading() && !this.loadFailed() && this.totalRecords() === 0,
  );
  protected readonly canCreate = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.PROJECT_CREATE),
  );
  protected readonly canJoin = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.PROJECT_JOIN_ALL),
  );

  constructor() {
    this.filterSubject
      .pipe(debounceTime(200), takeUntilDestroyed())
      .subscribe(() => this.loadFirstPage());
    this.loadSubject
      .pipe(
        switchMap(() => this.fetchPage()),
        takeUntilDestroyed(),
      )
      .subscribe((response) => {
        this.totalRecords.set(Number(response.headers.get(HttpHeader.TotalCount)));
        this.loading.set(false);
      });

    this.loadPage();
  }

  protected loadPage() {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.loadSubject.next();
  }

  protected onViewChange(view: ProjectView) {
    this.view.set(view);
    this.projects.set([]);
    this.joinableProjects.set([]);
    this.totalRecords.set(0);
    this.loadFirstPage();
  }

  protected onAddClick() {
    this.projectDialogs.create().subscribe(() => {
      if (this.view() === 'mine') {
        this.loadFirstPage();
      } else {
        this.onViewChange('mine');
      }
    });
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
    this.projectDialogs.edit(project).subscribe(() => this.loadPage());
  }

  protected onRemove(project: ProjectResponse) {
    this.projectDialogs.delete(project).subscribe(() => this.loadPageAfterRemoval());
  }

  protected onJoin({ id }: JoinableProjectResponse) {
    this.joiningId.set(id);
    this.projectMemberService.joinProject(id).subscribe({
      next: () => {
        this.notifications.success('modules.taskdule.pages.project-list.join-message');
        void this.router.navigate(projectTasksUrl(id));
      },
      error: () => this.joiningId.set(null),
    });
  }

  private fetchPage(): Observable<HttpResponse<unknown>> {
    const page: Observable<HttpResponse<unknown>> =
      this.view() === 'mine'
        ? this.projectService
            .getProjects(this.criteria)
            .pipe(tap(({ body }) => this.projects.set(body ?? [])))
        : this.projectService
            .getJoinableProjects(this.criteria)
            .pipe(tap(({ body }) => this.joinableProjects.set(body ?? [])));

    return page.pipe(
      catchError(() => {
        this.loading.set(false);
        this.loadFailed.set(!this.projects().length && !this.joinableProjects().length);
        return EMPTY;
      }),
    );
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
