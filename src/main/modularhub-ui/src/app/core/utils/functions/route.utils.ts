import { Data } from '@angular/router';

export interface RouteNode {
  readonly firstChild: RouteNode | null;
  readonly data: Data;
}

export function deepestTitle(route: RouteNode): string | undefined {
  let current = route;
  while (current.firstChild) {
    current = current.firstChild;
  }

  return current.data['title'];
}

export function topLevelPath(url: string): string {
  return url.split(/[/?#]/)[1] ?? '';
}
