import { Component, computed, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslatePipe } from '@ngx-translate/core';
import { Skeleton } from 'primeng/skeleton';
import { forkJoin } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import {
  ProjectSummary,
  projectSummary,
} from 'app/modules/taskdule/pages/project-summary/project-summary.utils';

@Component({
  selector: 'app-project-summary',
  imports: [TranslatePipe, Skeleton, LoadErrorComponent],
  templateUrl: './project-summary.component.html',
  host: { class: 'block' },
})
export class ProjectSummaryComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);
  private readonly workflowService = inject(WorkflowService);
  private readonly projectMemberService = inject(ProjectMemberService);

  readonly projectId = input.required<UUID>();

  protected readonly loadFailed = signal(false);
  private readonly summary = signal<ProjectSummary | undefined>(undefined);

  protected readonly closedTasks = computed(() => this.summary()?.closedTasks);
  protected readonly items = computed(() => [
    { key: 'tasks', icon: 'pi pi-list', count: this.summary()?.tasks },
    { key: 'members', icon: 'pi pi-users', count: this.summary()?.members },
    { key: 'states', icon: 'pi pi-sitemap', count: this.summary()?.states },
  ]);

  ngOnInit() {
    this.loadSummary();
  }

  protected onRetry() {
    this.loadFailed.set(false);
    this.loadSummary();
  }

  private loadSummary() {
    forkJoin([
      this.workflowService.getWorkflow(this.projectId()),
      this.projectMemberService.getMembers(this.projectId()),
    ])
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ([workflow, members]) => this.summary.set(projectSummary(workflow.states, members)),
        error: () => this.loadFailed.set(true),
      });
  }
}
