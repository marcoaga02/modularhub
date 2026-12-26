import { Component, computed, inject, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { MenuItem } from 'primeng/api';
import { Button } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { AccountService } from 'app/core/api/services/account.service';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

@Component({
  selector: 'app-project-card',
  imports: [RouterLink, TranslatePipe, Button, Menu],
  templateUrl: './project-card.component.html',
  host: {
    class: 'relative flex flex-col gap-3 rounded-xl border bg-content p-5 hover:bg-content-hover',
  },
})
export class ProjectCardComponent {
  private readonly accountService = inject(AccountService);

  readonly project = input.required<ProjectResponse>();
  readonly edit = output<ProjectResponse>();
  readonly remove = output<ProjectResponse>();

  protected readonly tasksUrl = computed(() => projectTasksUrl(this.project().id));
  protected readonly menuItems = computed<MenuItem[]>(() => {
    const items: MenuItem[] = [];
    if (this.accountService.hasPermission(TaskdulePermissions.PROJECT_UPDATE)) {
      items.push({
        label: 'general.button.label.edit',
        icon: 'pi pi-pencil',
        command: () => this.edit.emit(this.project()),
      });
    }
    if (this.accountService.hasPermission(TaskdulePermissions.PROJECT_DELETE)) {
      items.push({
        label: 'general.button.label.delete',
        icon: 'pi pi-trash',
        danger: true,
        command: () => this.remove.emit(this.project()),
      });
    }
    return items;
  });
}
