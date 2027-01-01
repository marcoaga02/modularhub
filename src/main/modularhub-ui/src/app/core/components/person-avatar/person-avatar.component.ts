import { Component, computed, inject, input } from '@angular/core';
import { Avatar } from 'primeng/avatar';
import { AccountService } from 'app/core/api/services/account.service';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getInitials } from 'app/core/utils/functions/person-name.utils';

@Component({
  selector: 'app-person-avatar',
  imports: [Avatar],
  templateUrl: './person-avatar.component.html',
  host: { class: 'inline-flex shrink-0' },
})
export class PersonAvatarComponent {
  private readonly accountService = inject(AccountService);

  readonly firstName = input.required<string>();
  readonly lastName = input.required<string>();
  readonly username = input.required<string>();
  readonly size = input<'small' | 'normal' | 'large'>('normal');

  protected readonly initials = computed(() => getInitials(this.firstName(), this.lastName()));
  protected readonly isCurrentUser = computed(() =>
    isCurrentAccount(this.username(), this.accountService.account()),
  );
}
