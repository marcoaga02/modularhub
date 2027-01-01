import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { map } from 'rxjs';
import { DetailRowComponent } from 'app/core/components/detail-row/detail-row.component';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/routing/urls';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';

@Component({
  selector: 'app-project-general',
  imports: [TranslatePipe, Button, DetailRowComponent, SectionTitleComponent],
  templateUrl: './project-general.component.html',
  host: { class: 'flex flex-col gap-6' },
})
export class ProjectGeneralComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly projectDialogs = inject(ProjectDialogsService);

  protected readonly project = toSignal(
    this.route.data.pipe(map((data): ProjectResponse => data['project'])),
    { requireSync: true },
  );

  protected onEditClick() {
    this.projectDialogs
      .edit(this.project())
      .subscribe(() =>
        this.router.navigate([], { relativeTo: this.route, onSameUrlNavigation: 'reload' }),
      );
  }

  protected onDeleteClick() {
    this.projectDialogs
      .delete(this.project())
      .subscribe(() => this.router.navigateByUrl(PROJECT_LIST_URL));
  }
}
