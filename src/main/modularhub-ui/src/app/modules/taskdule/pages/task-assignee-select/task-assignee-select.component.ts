import { booleanAttribute, Component, computed, inject, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Select } from 'primeng/select';
import { AccountService } from 'app/core/api/services/account.service';
import { TaskUserResponse } from 'app/modules/taskdule/api/generated';
import { TaskAssigneeComponent } from 'app/modules/taskdule/pages/task-assignee/task-assignee.component';
import { withAssignee } from 'app/modules/taskdule/pages/task-detail/task-detail.utils';
import { toAssigneeOptions } from 'app/modules/taskdule/pages/task-form/task-form.utils';
import { INLINE_SELECT_CLASS } from 'app/modules/taskdule/utils/constants/task-select';
import { currentUserFirst } from 'app/modules/taskdule/utils/functions/people.utils';

@Component({
  selector: 'app-task-assignee-select',
  imports: [FormsModule, TranslatePipe, Select, TaskAssigneeComponent],
  templateUrl: './task-assignee-select.component.html',
  host: { class: 'block min-w-0' },
})
export class TaskAssigneeSelectComponent {
  private readonly accountService = inject(AccountService);
  private readonly translateService = inject(TranslateService);

  readonly assignee = input.required<TaskUserResponse | undefined>();
  readonly members = input.required<TaskUserResponse[]>();
  readonly readOnly = input(false);
  readonly bordered = input(false, { transform: booleanAttribute });
  readonly assigneeChange = output<TaskUserResponse | undefined>();

  protected readonly inlineClass = INLINE_SELECT_CLASS;
  protected readonly assigneeOptions = computed(() =>
    toAssigneeOptions(
      currentUserFirst(
        withAssignee(this.members(), this.assignee()),
        this.accountService.account(),
      ),
      this.translateService.instant('modules.taskdule.pages.task-assignee.unassigned'),
    ),
  );
  protected readonly assigneeId = computed(() => this.assignee()?.userId ?? null);

  protected onAssigneeChange(assigneeId: string | null) {
    this.assigneeChange.emit(
      this.assigneeOptions().find(({ value }) => value === assigneeId)?.assignee,
    );
  }
}
