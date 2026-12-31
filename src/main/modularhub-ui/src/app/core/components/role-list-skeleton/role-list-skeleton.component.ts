import { Component } from '@angular/core';
import { Skeleton } from 'primeng/skeleton';
import { range } from 'app/core/utils/functions/collection.utils';

@Component({
  selector: 'app-role-list-skeleton',
  imports: [Skeleton],
  templateUrl: './role-list-skeleton.component.html',
  host: { class: 'flex min-h-0 flex-1 animate-appear gap-6' },
})
export class RoleListSkeletonComponent {
  protected readonly roles = range(6);
  protected readonly permissions = range(4);
}
