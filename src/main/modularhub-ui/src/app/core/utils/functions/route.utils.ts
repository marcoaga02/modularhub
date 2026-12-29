import { Data, Route } from '@angular/router';
import {
  Breadcrumb,
  BreadcrumbElement,
  BREADCRUMB_KEY,
  SHELL_CONTEXT_KEY,
  ShellContext,
} from 'app/core/routing/app-nav';

export interface RouteTreeNode<T> {
  readonly routeConfig: Route | null;
  readonly firstChild: T | null;
}

export interface DataRouteTreeNode<T> extends RouteTreeNode<T> {
  readonly snapshot: { readonly data: Data };
}

export interface ActiveBreadcrumb<T> {
  labelKey?: string;
  element?: BreadcrumbElement;
  linkTo?: T;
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

/**
 * Breadcrumbs declared by the configuration of the routes of the active branch, from the root. Each
 * one links to its route, unless that path has no page or opens the current one.
 */
export function findBreadcrumbs<T extends DataRouteTreeNode<T>>(root: T): ActiveBreadcrumb<T>[] {
  const breadcrumbs: ActiveBreadcrumb<T>[] = [];
  for (let route: T | null = root; route; route = route.firstChild) {
    const breadcrumb: Breadcrumb | undefined = route.routeConfig?.data?.[BREADCRUMB_KEY];
    if (breadcrumb) {
      const { label } = breadcrumb;
      breadcrumbs.push({
        ...(typeof label === 'string'
          ? { labelKey: label }
          : { element: label(route.snapshot.data) }),
        linkTo: hasPage(route.routeConfig!) && !opensCurrentPage(route) ? route : undefined,
      });
    }
  }
  return breadcrumbs;
}

function hasPage({ component, loadComponent, redirectTo, children }: Route): boolean {
  return (
    !!component ||
    !!loadComponent ||
    redirectTo !== undefined ||
    !!children?.some((child) => child.path === '' && hasPage(child))
  );
}

function opensCurrentPage<T extends RouteTreeNode<T>>({ routeConfig, firstChild }: T): boolean {
  if (!firstChild) {
    return true;
  }
  const defaultChild = routeConfig?.children?.find((child) => child.path === '');
  return (
    !!defaultChild &&
    firstChild.routeConfig?.path === (defaultChild.redirectTo ?? '') &&
    opensCurrentPage(firstChild)
  );
}
