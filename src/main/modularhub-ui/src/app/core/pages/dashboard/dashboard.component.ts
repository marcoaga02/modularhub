import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button, ButtonPassThroughOptions } from 'primeng/button';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { CORE_PAGES, SETTINGS_PATH } from 'app/core/routing/core-pages';
import { registeredPlugins } from 'app/core/utils/functions/nav.utils';
import { LocalizedDatePipe } from 'app/core/utils/pipes/localized-date-pipe';
import { PLUGIN_REGISTRY } from 'app/plugin-registry';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, TranslatePipe, Button, EmptyStateComponent, LocalizedDatePipe],
  templateUrl: './dashboard.component.html',
  host: { class: 'min-h-0 flex-1 overflow-auto' },
})
export class DashboardComponent {
  private readonly accountService = inject(AccountService);
  private readonly pluginService = inject(PluginService);

  protected readonly settingsButtonPT: ButtonPassThroughOptions = {
    root: { class: 'bg-content hover:bg-content-hover' },
  };
  protected readonly settingsPath = `/${SETTINGS_PATH}`;
  protected readonly today = new Date();

  protected readonly account = this.accountService.account;

  protected readonly apps = computed(() =>
    registeredPlugins(this.pluginService.plugins(), PLUGIN_REGISTRY),
  );
  protected readonly canOpenSettings = computed(() =>
    CORE_PAGES.some((page) => this.accountService.hasPermission(page.permission)),
  );
}
