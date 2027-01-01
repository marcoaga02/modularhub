import { Component, computed, inject, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { AccountService } from 'app/core/api/services/account.service';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { LocalizedDatePipe } from 'app/core/utils/pipes/localized-date-pipe';
import { TaskDetailResponse } from 'app/modules/taskdule/api/generated';
import { taskAudit } from 'app/modules/taskdule/pages/task-detail/task-detail.utils';

@Component({
  selector: 'app-task-activity',
  imports: [TranslatePipe, Avatar, LocalizedDatePipe],
  templateUrl: './task-activity.component.html',
})
export class TaskActivityComponent {
  private readonly accountService = inject(AccountService);

  readonly task = input.required<TaskDetailResponse>();

  protected readonly entries = computed(() =>
    taskAudit(this.task()).map(({ action, on, by }) => ({
      action,
      on,
      person: by && {
        fullName: getFullName(by.firstname, by.lastname),
        initials: getInitials(by.firstname, by.lastname),
        isCurrentUser: isCurrentAccount(by.username, this.accountService.account()),
      },
    })),
  );
}
