import { Component, input } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { RadioButton } from 'primeng/radiobutton';
import { ProjectRole } from 'app/modules/taskdule/api/generated';

@Component({
  selector: 'app-project-role-options',
  imports: [ReactiveFormsModule, TranslatePipe, RadioButton],
  templateUrl: './project-role-options.component.html',
  host: { class: 'flex flex-col divide-y overflow-hidden rounded-lg border bg-content' },
})
export class ProjectRoleOptionsComponent {
  readonly control = input.required<FormControl<ProjectRole> | FormControl<ProjectRole | null>>();

  protected readonly roles = Object.values(ProjectRole);
}
