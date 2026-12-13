import { Data } from '@angular/router';

/** The part of a route snapshot read by `deepestTitle`, so plain objects can be passed too. */
export interface RouteNode {
  readonly firstChild: RouteNode | null;
  readonly data: Data;
}

/** Title of the deepest route, without falling back to the titles of its parents. */
export function deepestTitle(route: RouteNode): string | undefined {
  let current = route;
  while (current.firstChild) {
    current = current.firstChild;
  }

  return current.data['title'];
}

/** First segment of the URL path, ignoring query and fragment; empty for the root. */
export function topLevelPath(url: string): string {
  return url.split(/[/?#]/)[1] ?? '';
}
