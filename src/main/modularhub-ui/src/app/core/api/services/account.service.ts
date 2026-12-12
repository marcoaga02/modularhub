import { inject, Injectable, signal } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { firstValueFrom, ReplaySubject, tap } from 'rxjs';
import {
  Account,
  AccountApiService,
  AccountPreferencesResponse,
  AccountPreferencesUpdate,
} from 'app/core/api/generated';
import { AuthService } from 'app/core/auth/auth.service';

@Injectable({
  providedIn: 'root',
})
export class AccountService {
  private readonly accountApi = inject(AccountApiService);
  private readonly translateService = inject(TranslateService);
  private readonly authService = inject(AuthService);

  private readonly currentAccount = signal<Account | null>(null);
  readonly account = this.currentAccount.asReadonly();
  private readonly loaded = new ReplaySubject<void>(1);

  /**
   * Loads the account of the logged in user and switches to its language. Without a token or on
   * error the account stays null.
   */
  load(): void {
    if (!this.authService.hasValidAccessToken()) {
      this.loaded.next();
      return;
    }

    this.accountApi.getCurrentAccount().subscribe({
      next: (account) => this.onSuccess(account),
      error: () => this.onError(),
    });
  }

  private onSuccess(account: Account) {
    this.translateService.use(account.preferences.language);
    this.currentAccount.set(account);
    this.loaded.next();
  }

  private onError() {
    this.currentAccount.set(null);
    this.loaded.next();
  }

  hasPermission(permission: string): boolean {
    return this.currentAccount()?.permissions.includes(permission) ?? false;
  }

  /** Resolves once the first load has finished, whatever its outcome. */
  whenLoaded(): Promise<void> {
    return firstValueFrom(this.loaded);
  }

  /** Refreshes the token, ignoring failures, and loads the account again. */
  async reload(): Promise<void> {
    await this.authService.refreshToken().catch(() => undefined);
    this.load();
  }

  /** Saves the preferences and applies them to the account and to the UI language. */
  updateCurrentAccountPreferences(preferences: AccountPreferencesUpdate) {
    return this.accountApi
      .updatePreferences(preferences)
      .pipe(tap((updated) => this.applyPreferences(updated)));
  }

  private applyPreferences(preferences: AccountPreferencesResponse) {
    this.translateService.use(preferences.language);
    this.currentAccount.update((account) => account && { ...account, preferences });
  }
}
