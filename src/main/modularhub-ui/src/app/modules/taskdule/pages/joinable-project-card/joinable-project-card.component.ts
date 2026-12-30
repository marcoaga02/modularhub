import { Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { JoinableProjectResponse } from 'app/modules/taskdule/api/generated';

@Component({
  selector: 'app-joinable-project-card',
  imports: [TranslatePipe, Button, Tooltip],
  templateUrl: './joinable-project-card.component.html',
  host: { class: 'flex flex-col gap-3 rounded-xl border bg-content p-5' },
})
export class JoinableProjectCardComponent {
  readonly project = input.required<JoinableProjectResponse>();
  readonly joining = input.required<boolean>();
  readonly disabled = input.required<boolean>();
  readonly join = output<JoinableProjectResponse>();
}
