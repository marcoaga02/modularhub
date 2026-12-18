import { Route } from '@angular/router';

/**
 * Page loaded for each plugin path returned by the backend. A plugin missing here gets no route.
 */
export const PLUGIN_REGISTRY: Record<string, Route['loadComponent']> = {
  // TODO rimuovere/aggiornare home ed aggiungere gli altri plugin
  home: () =>
    import('app/modules/home-page-placeholder/home-page-placeholder.component').then(
      (m) => m.HomePagePlaceholderComponent,
    ),
  'user-management': () =>
    import('app/modules/user-management/pages/user-list/user-list.component').then(
      (m) => m.UserListComponent,
    ),
  taskdule: () =>
    import('app/modules/taskdule/pages/project-list/project-list.component').then(
      (m) => m.ProjectListComponent,
    ),
};
