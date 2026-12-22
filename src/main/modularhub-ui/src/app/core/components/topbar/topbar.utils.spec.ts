import { Plugin } from 'app/core/api/generated';
import { findCurrentApp } from 'app/core/components/topbar/topbar.utils';
import { SETTINGS_APP, SETTINGS_PATH } from 'app/core/routing/core-pages';

describe('topbar utils', () => {
  describe('findCurrentApp', () => {
    const users: Plugin = { path: 'users', name: 'users.name', icon: 'pi pi-users' };
    const reports: Plugin = { path: 'reports', name: 'reports.name', icon: 'pi pi-chart-bar' };

    it('should return the plugin open at the path', () => {
      expect(findCurrentApp('reports', [users, reports])).toBe(reports);
    });

    it('should return the settings at the settings path', () => {
      expect(findCurrentApp(SETTINGS_PATH, [users])).toBe(SETTINGS_APP);
    });

    it('should return no app on the dashboard or on a path of no plugin', () => {
      expect(findCurrentApp('', [users])).toBeUndefined();
      expect(findCurrentApp('unknown', [users])).toBeUndefined();
    });
  });
});
