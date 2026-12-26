import { inject, Injectable } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Data, NavigationEnd, Router } from '@angular/router';
import { filter, map } from 'rxjs';
import { AccountService } from 'app/core/api/services/account.service';
import { ShellContext } from 'app/core/routing/app-nav';
import { authorizedNavItems } from 'app/core/utils/functions/nav.utils';
import { findShellRoute } from 'app/core/utils/functions/route.utils';

export interface ActiveShellContext extends ShellContext {
  route: ActivatedRoute;
  data: Data;
}

/**
 * Shell context of the current page, declared by a route in its `data`, with the sidebar items
 * allowed by the permissions, the route that declares it and its data. Updated at every
 * navigation.
 */
@Injectable({
  providedIn: 'root',
})
export class ShellContextService {
  private readonly router = inject(Router);
  private readonly accountService = inject(AccountService);

  readonly context = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map(() => this.findContext()),
    ),
    { initialValue: this.findContext() },
  );

  private findContext(): ActiveShellContext | undefined {
    const found = findShellRoute(this.router.routerState.root);
    if (!found) {
      return undefined;
    }

    const { route, context } = found;
    return {
      ...context,
      navItems: authorizedNavItems(
        context.navItems,
        this.accountService.account()?.permissions ?? [],
      ),
      route,
      data: route.snapshot.data,
    };
  }
}
