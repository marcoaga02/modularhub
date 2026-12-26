import { Component, computed, input } from '@angular/core';
import { Data } from '@angular/router';
import { LabelBadgeComponent } from 'app/core/components/label-badge/label-badge.component';
import { ShellTopbar } from 'app/core/routing/app-nav';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';

@Component({
  selector: 'app-project-topbar',
  imports: [LabelBadgeComponent],
  templateUrl: './project-topbar.component.html',
  host: { class: 'min-w-0 text-sm' },
})
export class ProjectTopbarComponent implements ShellTopbar {
  readonly data = input.required<Data>();

  protected readonly project = computed<ProjectResponse>(() => this.data()['project']);
}
