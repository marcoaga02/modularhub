import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import { CdkScrollable } from '@angular/cdk/scrolling';
import {
  afterNextRender,
  Component,
  computed,
  inject,
  Injector,
  input,
  output,
  signal,
  viewChildren,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Skeleton } from 'primeng/skeleton';
import { Tooltip } from 'primeng/tooltip';
import { UUID } from 'app/core/api/models/uuid';
import { range } from 'app/core/utils/functions/collection.utils';
import {
  TaskResponse,
  TaskStateResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { TaskAssigneeComponent } from 'app/modules/taskdule/pages/task-assignee/task-assignee.component';
import { BoardColumn, boardColumns } from 'app/modules/taskdule/pages/task-board/task-board.utils';
import { TASK_PRIORITY_ICONS } from 'app/modules/taskdule/utils/constants/task-priority';

export interface TaskStateChange {
  taskId: UUID;
  state: TaskStateResponse;
}

const SKELETON_COLUMNS = 3;

@Component({
  selector: 'app-task-board',
  imports: [
    CdkDrag,
    CdkDropList,
    CdkDropListGroup,
    CdkScrollable,
    RouterLink,
    TranslatePipe,
    Skeleton,
    Tooltip,
    TaskAssigneeComponent,
  ],
  templateUrl: './task-board.component.html',
  host: { class: 'block' },
})
export class TaskBoardComponent {
  private readonly injector = inject(Injector);

  readonly tasks = input.required<TaskResponse[]>();
  readonly workflow = input.required<WorkflowResponse>();
  readonly loading = input(false);
  readonly readOnly = input(false);
  readonly stateChange = output<TaskStateChange>();

  private readonly cards = viewChildren<CdkDrag<TaskResponse>>(CdkDrag);

  protected readonly priorityIcons = TASK_PRIORITY_ICONS;
  protected readonly skeletonColumns = range(SKELETON_COLUMNS);

  protected readonly dragged = signal<TaskResponse | null>(null);
  protected readonly movedTaskId = signal<UUID | null>(null);

  protected readonly columns = computed(() =>
    boardColumns(this.workflow(), this.tasks(), this.dragged()),
  );

  protected readonly canEnter = (_: CdkDrag, { data }: CdkDropList<BoardColumn>) => data.reachable;

  protected onDrop({
    item,
    container,
    isPointerOverContainer,
  }: CdkDragDrop<BoardColumn, BoardColumn, TaskResponse>) {
    const { id: taskId, state: previousState } = item.data;
    const { state } = container.data;
    if (!isPointerOverContainer || state.id === previousState.id) {
      return;
    }

    this.stateChange.emit({ taskId, state });
    this.movedTaskId.set(taskId);
    afterNextRender(() => this.scrollToCard(taskId), { injector: this.injector });
  }

  private scrollToCard(taskId: UUID) {
    this.cards()
      .find(({ data }) => data.id === taskId)
      ?.element.nativeElement.scrollIntoView({ block: 'nearest' });
  }
}
