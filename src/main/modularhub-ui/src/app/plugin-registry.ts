import { Route } from '@angular/router';

/**
 * Routes loaded for each plugin path returned by the backend. A plugin missing here gets no route.
 */
export const PLUGIN_REGISTRY: Record<string, Route['loadChildren']> = {
  // TODO rimuovere/aggiornare home ed aggiungere gli altri plugin
  home: () =>
    import('app/modules/home-page-placeholder/home-page-placeholder.component').then((m) => [
      { path: '', component: m.HomePagePlaceholderComponent },
    ]),
  'user-management': () =>
    import('app/modules/user-management/user-management.routes').then(
      (m) => m.USER_MANAGEMENT_ROUTES,
    ),
  taskdule: () => import('app/modules/taskdule/taskdule.routes').then((m) => m.TASKDULE_ROUTES),
};
