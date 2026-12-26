import { Route } from '@angular/router';
import { SHELL_CONTEXT_KEY, ShellContext } from 'app/core/routing/app-nav';

export interface RouteTreeNode<T> {
  readonly routeConfig: Route | null;
  readonly firstChild: T | null;
}

/** First segment of the URL path, ignoring query and fragment; empty for the root. */
export function topLevelPath(url: string): string {
  return url.split(/[/?#]/)[1] ?? '';
}

/**
 * Deepest route of the active branch whose configuration declares a shell context, with that
 * context; the data inherited by the child routes is ignored.
 */
export function findShellRoute<T extends RouteTreeNode<T>>(
  root: T,
): { route: T; context: ShellContext } | undefined {
  let found: { route: T; context: ShellContext } | undefined;
  for (let route: T | null = root; route; route = route.firstChild) {
    const context: ShellContext | undefined = route.routeConfig?.data?.[SHELL_CONTEXT_KEY];
    if (context) {
      found = { route, context };
    }
  }
  return found;
}
