import { Component, computed, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { Message } from 'primeng/message';
import { startWith, switchMap } from 'rxjs';
import { PermissionGroup } from 'app/core/api/generated';
import {
  summarizeSelection,
  toggleGroup,
} from 'app/core/components/role-permissions/role-permissions.utils';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';

/** Permissions of a role to choose from, by group. */
@Component({
  selector: 'app-role-permissions',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Avatar,
    Button,
    Checkbox,
    Message,
    SectionTitleComponent,
  ],
  templateUrl: './role-permissions.component.html',
  host: { class: 'flex flex-col gap-4' },
})
export class RolePermissionsComponent {
  readonly control = input.required<FormControl<string[]>>();
  readonly groups = input.required<PermissionGroup[]>();
  readonly readOnly = input.required<boolean>();

  private readonly selected = toSignal(
    toObservable(this.control).pipe(
      switchMap((control) => control.valueChanges.pipe(startWith(control.value))),
    ),
    { initialValue: [] },
  );

  protected readonly selection = computed(() => summarizeSelection(this.groups(), this.selected()));

  protected isMissing(): boolean {
    const control = this.control();
    return control.touched && control.hasError('required');
  }

  protected onToggleGroupClick(group: PermissionGroup) {
    this.control().setValue(toggleGroup(this.control().value, group));
  }
}
