import {
  afterNextRender,
  Component,
  computed,
  inject,
  Injector,
  input,
  output,
  viewChild,
} from '@angular/core';
import {
  CdkDrag,
  CdkDragDrop,
  CdkDragHandle,
  CdkDropList,
  moveItemInArray,
} from '@angular/cdk/drag-drop';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { TranslatePipe } from '@ngx-translate/core';
import { Badge } from 'primeng/badge';
import { Tag } from 'primeng/tag';
import { UUID } from 'app/core/api/models/uuid';
import { DragHandleComponent } from 'app/core/components/drag-handle/drag-handle.component';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import { stateTransitions } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';

@Component({
  selector: 'app-workflow-states',
  imports: [
    CdkDrag,
    CdkDragHandle,
    CdkDropList,
    CdkScrollable,
    TranslatePipe,
    Badge,
    Tag,
    DragHandleComponent,
    WorkflowStateTagsComponent,
  ],
  templateUrl: './workflow-states.component.html',
  host: { class: 'flex max-h-[40rem] flex-col overflow-hidden rounded-xl border bg-content' },
})
export class WorkflowStatesComponent {
  private readonly injector = inject(Injector);

  readonly states = input.required<WorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly canManage = input.required<boolean>();
  readonly selectedId = input<UUID>();
  readonly draftName = input<string | null>(null);
  readonly selectState = output<UUID>();
  readonly reorder = output<WorkflowStateResponse[]>();

  private readonly scrollable = viewChild.required(CdkScrollable);

  protected readonly rows = computed(() =>
    this.states().map((state) => stateTransitions(state, this.transitions())),
  );

  scrollToEnd() {
    afterNextRender(() => this.scrollable().scrollTo({ bottom: 0 }), { injector: this.injector });
  }

  protected onDrop(event: CdkDragDrop<unknown>) {
    if (event.previousIndex === event.currentIndex) {
      return;
    }

    const states = [...this.states()];
    moveItemInArray(states, event.previousIndex, event.currentIndex);
    this.reorder.emit(states);
  }
}
