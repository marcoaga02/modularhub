import { Component, computed, input } from '@angular/core';
import { Tag } from 'primeng/tag';
import { RoleSummary } from 'app/core/api/generated';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { toUserRoleItems } from 'app/modules/user-management/utils/functions/user-roles.utils';

@Component({
  selector: 'app-user-role-tags',
  imports: [Tag],
  templateUrl: './user-role-tags.component.html',
  host: { class: 'flex max-w-64 gap-1' },
})
export class UserRoleTagsComponent {
  private readonly currentLang = injectCurrentLang();

  readonly roles = input.required<RoleSummary[]>();

  protected readonly roleItems = computed(() => toUserRoleItems(this.roles(), this.currentLang()));
}
