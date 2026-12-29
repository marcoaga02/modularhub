import { Data, Routes } from '@angular/router';

export interface AppNavItem {
  labelKey: string;
  icon: string;
  path: string;
  permission?: string;
  children?: AppNavChild[];
}

export type AppNavChild = Pick<AppNavItem, 'labelKey' | 'path'>;

export interface RegisteredApp {
  routes: Routes;
  navItems: AppNavItem[];
}

export interface AppInfo {
  name: string;
  icon?: string;
}

export interface ShellApp extends AppInfo {
  navItems: AppNavItem[];
}

export interface ShellContext {
  navItems: (data: Data) => AppNavItem[];
  back: AppNavItem;
}

/** Element shown in a breadcrumb: its code, preceding the name when there is one. */
export interface BreadcrumbElement {
  code: string;
  name?: string;
}

/**
 * Topbar entry of a route, declared in its `data`: the label is an i18n key, or a function that
 * takes the element to show from the resolved data.
 */
export interface Breadcrumb {
  label: string | ((data: Data) => BreadcrumbElement);
}

export const SHELL_CONTEXT_KEY = 'shell';
export const BREADCRUMB_KEY = 'breadcrumb';
