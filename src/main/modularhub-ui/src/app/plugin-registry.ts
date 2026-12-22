import { RegisteredApp } from 'app/core/routing/app-nav';
import { TASKDULE_NAV_ITEMS, TASKDULE_ROUTES } from 'app/modules/taskdule/taskdule.routes';
import {
  USER_MANAGEMENT_NAV_ITEMS,
  USER_MANAGEMENT_ROUTES,
} from 'app/modules/user-management/user-management.routes';

/**
 * Routes and sidebar items of each plugin path returned by the backend. A plugin missing here gets
 * no route.
 */
export const PLUGIN_REGISTRY: Record<string, RegisteredApp> = {
  'user-management': { routes: USER_MANAGEMENT_ROUTES, navItems: USER_MANAGEMENT_NAV_ITEMS },
  taskdule: { routes: TASKDULE_ROUTES, navItems: TASKDULE_NAV_ITEMS },
};
