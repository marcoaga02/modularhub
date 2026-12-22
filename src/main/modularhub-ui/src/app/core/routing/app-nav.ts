import { Routes } from '@angular/router';

export interface AppNavItem {
  labelKey: string;
  icon: string;
  path: string;
  permission?: string;
}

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
