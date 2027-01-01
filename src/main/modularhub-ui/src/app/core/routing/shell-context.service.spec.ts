import { Component, inject, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, RouterOutlet } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AccountService } from 'app/core/api/services/account.service';
import { AppNavItem, ShellContext } from 'app/core/routing/app-nav';
import { ShellContextService } from 'app/core/routing/shell-context.service';

@Component({ template: '' })
class PageStub {}

@Component({ template: '<router-outlet />', imports: [RouterOutlet] })
class ShellStub {
  readonly context = inject(ShellContextService).context;
}

describe('ShellContextService', () => {
  const tasks: AppNavItem = { labelKey: 'tasks', icon: 'pi pi-list', path: 'tasks' };
  const settings: AppNavItem = {
    labelKey: 'settings',
    icon: 'pi pi-cog',
    path: 'settings',
    permission: 'TASKDULE:PROJECT_CREATE',
  };
  const reports: AppNavItem = { labelKey: 'reports', icon: 'pi pi-chart-bar', path: 'reports' };
  const context: ShellContext = {
    navItems: ({ title }) => (title === 'project' ? [tasks, settings] : [reports]),
    back: { labelKey: 'all-projects', icon: 'pi pi-angle-left', path: '/projects' },
  };

  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          {
            path: 'projects/:uuid',
            data: { shell: context, title: 'project' },
            children: [{ path: 'tasks', component: PageStub }],
          },
          {
            path: 'shell',
            component: ShellStub,
            children: [
              {
                path: 'projects/:uuid',
                data: { shell: context, title: 'project' },
                children: [{ path: 'tasks', component: PageStub }],
              },
            ],
          },
          { path: 'other', component: PageStub },
        ]),
        { provide: AccountService, useValue: { account: signal({ permissions: [] }) } },
      ],
    });
    harness = await RouterTestingHarness.create();
  });

  it('should expose the context of the declaring route with the authorized items of its data', async () => {
    const service = TestBed.inject(ShellContextService);
    await harness.navigateByUrl('/projects/42/tasks');

    const active = service.context();
    expect(active?.navItems).toEqual([tasks]);
    expect(active?.back).toEqual(context.back);
    expect(active?.route.snapshot.paramMap.get('uuid')).toBe('42');
  });

  it('should open a page with a context as the first one of the app', async () => {
    const shell = await harness.navigateByUrl('/shell/projects/42/tasks', ShellStub);

    expect(TestBed.inject(Router).url).toBe('/shell/projects/42/tasks');
    expect(shell.context()?.navItems).toEqual([tasks]);
  });

  it('should have no context on a page that does not declare one', async () => {
    const service = TestBed.inject(ShellContextService);
    await harness.navigateByUrl('/projects/42/tasks');
    await harness.navigateByUrl('/other');

    expect(service.context()).toBeUndefined();
  });
});
