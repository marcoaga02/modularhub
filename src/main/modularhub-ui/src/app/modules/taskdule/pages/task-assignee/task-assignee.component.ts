import { booleanAttribute, Component, computed, inject, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Tooltip } from 'primeng/tooltip';
import { AccountService } from 'app/core/api/services/account.service';
import { PersonAvatarComponent } from 'app/core/components/person-avatar/person-avatar.component';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName } from 'app/core/utils/functions/person-name.utils';
import { TaskUserResponse } from 'app/modules/taskdule/api/generated';

@Component({
  selector: 'app-task-assignee',
  imports: [TranslatePipe, Tooltip, PersonAvatarComponent],
  templateUrl: './task-assignee.component.html',
  host: { class: 'flex min-w-0 items-center gap-2' },
})
export class TaskAssigneeComponent {
  private readonly accountService = inject(AccountService);

  readonly assignee = input<TaskUserResponse>();
  readonly detailed = input(false, { transform: booleanAttribute });

  protected readonly person = computed(() => {
    const assignee = this.assignee();

    return (
      assignee && {
        ...assignee,
        fullName: getFullName(assignee.firstname, assignee.lastname),
        isCurrentUser: isCurrentAccount(assignee.username, this.accountService.account()),
      }
    );
  });
}
