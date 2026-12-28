import { booleanAttribute, Component, computed, inject, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { AccountService } from 'app/core/api/services/account.service';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { TaskAssigneeResponse } from 'app/modules/taskdule/api/generated';

@Component({
  selector: 'app-task-assignee',
  imports: [TranslatePipe, Avatar],
  templateUrl: './task-assignee.component.html',
  host: { class: 'flex min-w-0 items-center gap-2' },
})
export class TaskAssigneeComponent {
  private readonly accountService = inject(AccountService);

  readonly assignee = input<TaskAssigneeResponse>();
  readonly detailed = input(false, { transform: booleanAttribute });

  protected readonly person = computed(() => {
    const assignee = this.assignee();

    return (
      assignee && {
        fullName: getFullName(assignee.firstname, assignee.lastname),
        initials: getInitials(assignee.firstname, assignee.lastname),
        username: assignee.username,
        isCurrentUser: isCurrentAccount(assignee.username, this.accountService.account()),
      }
    );
  });
}
