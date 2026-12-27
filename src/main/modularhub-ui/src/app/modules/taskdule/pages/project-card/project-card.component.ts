import { Component, computed, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { MenuItem } from 'primeng/api';
import { Button } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { ProjectResponse, ProjectRole } from 'app/modules/taskdule/api/generated';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';

@Component({
  selector: 'app-project-card',
  imports: [RouterLink, TranslatePipe, Button, Menu],
  templateUrl: './project-card.component.html',
  host: {
    class: 'relative flex flex-col gap-3 rounded-xl border bg-content p-5 hover:bg-content-hover',
  },
})
export class ProjectCardComponent {
  readonly project = input.required<ProjectResponse>();
  readonly edit = output<ProjectResponse>();
  readonly remove = output<ProjectResponse>();

  protected readonly tasksUrl = computed(() => projectTasksUrl(this.project().id));
  protected readonly canManage = computed(() => this.project().role === ProjectRole.Admin);
  protected readonly menuItems: MenuItem[] = [
    {
      label: 'general.button.label.edit',
      icon: 'pi pi-pencil',
      command: () => this.edit.emit(this.project()),
    },
    {
      label: 'general.button.label.delete',
      icon: 'pi pi-trash',
      danger: true,
      command: () => this.remove.emit(this.project()),
    },
  ];
}
