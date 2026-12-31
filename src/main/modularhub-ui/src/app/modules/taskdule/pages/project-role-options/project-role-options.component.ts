import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ProgressSpinner } from 'primeng/progressspinner';
import { RadioButton } from 'primeng/radiobutton';
import { retry } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { toRoleOptions } from 'app/modules/taskdule/pages/project-role-options/project-role-options.utils';

@Component({
  selector: 'app-project-role-options',
  imports: [ReactiveFormsModule, ProgressSpinner, RadioButton],
  templateUrl: './project-role-options.component.html',
  host: { class: 'flex flex-col divide-y overflow-hidden rounded-lg border bg-content' },
})
export class ProjectRoleOptionsComponent {
  private readonly currentLang = injectCurrentLang();

  readonly control = input.required<FormControl<UUID> | FormControl<UUID | null>>();
  readonly canAssignAdmin = input.required<boolean>();

  protected readonly loading = signal(true);
  private readonly roles = signal<ProjectRoleResponse[]>([]);

  protected readonly options = computed(() =>
    toRoleOptions(this.roles(), this.currentLang(), this.canAssignAdmin()),
  );

  constructor() {
    inject(ProjectRoleService)
      .getRoles()
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }), takeUntilDestroyed())
      .subscribe({
        next: (roles) => {
          this.roles.set(roles);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }
}
