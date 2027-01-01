import { Component, computed, inject, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { AccountService } from 'app/core/api/services/account.service';
import { PersonAvatarComponent } from 'app/core/components/person-avatar/person-avatar.component';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName } from 'app/core/utils/functions/person-name.utils';
import { LocalizedDatePipe } from 'app/core/utils/pipes/localized-date-pipe';
import { TaskDetailResponse } from 'app/modules/taskdule/api/generated';
import { taskAudit } from 'app/modules/taskdule/pages/task-detail/task-detail.utils';

@Component({
  selector: 'app-task-activity',
  imports: [TranslatePipe, PersonAvatarComponent, LocalizedDatePipe],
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
        ...by,
        fullName: getFullName(by.firstname, by.lastname),
        isCurrentUser: isCurrentAccount(by.username, this.accountService.account()),
      },
    })),
  );
}
