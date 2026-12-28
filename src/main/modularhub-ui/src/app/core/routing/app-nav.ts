import { InputSignal, Type } from '@angular/core';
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

export interface ShellTopbar {
  readonly data: InputSignal<Data>;
}

export interface ShellContext {
  navItems: (data: Data) => AppNavItem[];
  back: AppNavItem;
  topbar?: Type<ShellTopbar>;
}

export const SHELL_CONTEXT_KEY = 'shell';
