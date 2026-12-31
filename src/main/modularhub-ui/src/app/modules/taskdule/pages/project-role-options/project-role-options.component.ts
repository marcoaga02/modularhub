import { Component, computed, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RadioButton } from 'primeng/radiobutton';
import { LoadingSpinnerComponent } from 'app/core/components/loading-spinner/loading-spinner.component';
import { UUID } from 'app/core/api/models/uuid';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { toRoleOptions } from 'app/modules/taskdule/pages/project-role-options/project-role-options.utils';

@Component({
  selector: 'app-project-role-options',
  imports: [ReactiveFormsModule, LoadingSpinnerComponent, RadioButton],
  templateUrl: './project-role-options.component.html',
  host: { class: 'flex flex-col divide-y overflow-hidden rounded-lg border bg-content' },
})
export class ProjectRoleOptionsComponent {
  private readonly currentLang = injectCurrentLang();

  readonly control = input.required<FormControl<UUID> | FormControl<UUID | null>>();
  readonly canAssignAdmin = input.required<boolean>();
  readonly loadFailed = output<void>();

  protected readonly loading = signal(true);
  private readonly roles = signal<ProjectRoleResponse[]>([]);

  protected readonly options = computed(() =>
    toRoleOptions(this.roles(), this.currentLang(), this.canAssignAdmin()),
  );

  constructor() {
    inject(ProjectRoleService)
      .getRoles()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (roles) => {
          this.roles.set(roles);
          this.loading.set(false);
        },
        error: () => this.loadFailed.emit(),
      });
  }
}
