import { Component } from '@angular/core';
import { Skeleton } from 'primeng/skeleton';
import { range } from 'app/core/utils/functions/collection.utils';

@Component({
  selector: 'app-workflow-skeleton',
  imports: [Skeleton],
  templateUrl: './workflow-skeleton.component.html',
  host: {
    class: 'grid animate-appear items-start gap-4 lg:grid-cols-[minmax(0,24rem)_minmax(0,1fr)]',
  },
})
export class WorkflowSkeletonComponent {
  protected readonly states = range(4);
  protected readonly transitions = range(3);
}
