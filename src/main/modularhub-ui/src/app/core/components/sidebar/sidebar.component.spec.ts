import { Component, signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { SidebarComponent } from 'app/core/components/sidebar/sidebar.component';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { Plugin } from 'app/core/api/generated';
import { CorePermissions } from 'app/core/utils/constants/permissions';

@Component({ template: '' })
class DummyComponent {}

describe('SidebarComponent', () => {
  const usersPlugin: Plugin = {
    path: 'users',
    name: 'users',
    description: 'users.description',
    icon: 'pi pi-users',
  };
  const reportsPlugin: Plugin = {
    path: 'reports',
    name: 'reports',
    description: 'reports.description',
    icon: 'pi pi-chart-bar',
  };

  let fixture: ComponentFixture<SidebarComponent>;
  let element: HTMLElement;
  let authService: { logout: ReturnType<typeof vi.fn> };
  let account: WritableSignal<{ permissions: string[] } | null>;

  beforeEach(async () => {
    authService = { logout: vi.fn() };
    account = signal({ permissions: [] });

    await TestBed.configureTestingModule({
      imports: [SidebarComponent],
      providers: [
        provideTranslateService(),
        provideRouter([
          { path: 'users', component: DummyComponent },
          { path: 'reports', component: DummyComponent },
          { path: 'roles', component: DummyComponent },
        ]),
        { provide: PluginService, useValue: { plugins: signal([usersPlugin, reportsPlugin]) } },
        { provide: AuthService, useValue: authService },
        { provide: AccountService, useValue: { account } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SidebarComponent);
    element = fixture.nativeElement;
    await fixture.whenStable();
  });

  function menuLinks(): HTMLAnchorElement[] {
    return Array.from(element.querySelectorAll<HTMLAnchorElement>('nav a'));
  }

  function settingsButton(): HTMLButtonElement | null {
    return element.querySelector<HTMLButtonElement>('nav button[aria-expanded]');
  }

  function settingsLinks(): HTMLAnchorElement[] {
    return Array.from(element.querySelectorAll<HTMLAnchorElement>('nav li ul a'));
  }

  async function grantPermissions(...permissions: string[]) {
    account.set({ permissions });
    await fixture.whenStable();
  }

  function nav(): HTMLElement {
    return element.querySelector('nav')!;
  }

  function logo(): HTMLImageElement | null {
    return element.querySelector<HTMLImageElement>('nav img[alt="ModularHub"]');
  }

  function toggleButton(): HTMLButtonElement {
    return element.querySelector<HTMLButtonElement>('nav button')!;
  }

  async function click(target: HTMLElement) {
    target.click();
    await fixture.whenStable();
  }

  async function hover(target: HTMLElement, type: 'mouseenter' | 'mouseleave') {
    target.dispatchEvent(new MouseEvent(type));
    await fixture.whenStable();
  }

  it('should start pinned with a link and a description for every plugin', () => {
    expect(menuLinks().map((link) => link.getAttribute('href'))).toEqual(['/users', '/reports']);
    expect(logo()).not.toBeNull();
    expect(element.textContent).toContain('users.description');
    expect(element.textContent).toContain('reports.description');
    expect(element.classList).toContain('w-64');
    expect(toggleButton().getAttribute('aria-label')).toBe('core.components.sidebar.collapse');
  });

  it('should show only the icons when it is collapsed', async () => {
    await click(toggleButton());

    expect(menuLinks()).toHaveLength(2);
    expect(element.textContent).not.toContain('users.description');
    expect(logo()).toBeNull();
    expect(element.classList).toContain('w-16');
    expect(toggleButton().getAttribute('aria-label')).toBe('core.components.sidebar.expand');
  });

  it('should float over the page without taking space when hovered while collapsed', async () => {
    await click(toggleButton());

    await hover(toggleButton(), 'mouseenter');

    expect(element.textContent).toContain('users.description');
    expect(logo()).not.toBeNull();
    expect(toggleButton().classList).toContain('order-first');
    expect(nav().classList).toContain('w-64');
    expect(nav().classList).toContain('shadow-xl');
    expect(element.classList).toContain('w-16');
  });

  it('should stay collapsed when the pointer enters the sidebar outside the toggle', async () => {
    await click(toggleButton());

    await hover(nav(), 'mouseenter');

    expect(element.textContent).not.toContain('users.description');
    expect(nav().classList).toContain('w-16');
  });

  it('should collapse again when the pointer leaves the floating sidebar', async () => {
    await click(toggleButton());
    await hover(toggleButton(), 'mouseenter');

    await hover(nav(), 'mouseleave');

    expect(element.textContent).not.toContain('users.description');
    expect(nav().classList).toContain('w-16');
  });

  it('should pin the floating sidebar when the toggle is clicked', async () => {
    await click(toggleButton());
    await hover(toggleButton(), 'mouseenter');

    await click(toggleButton());

    expect(element.classList).toContain('w-64');
    expect(nav().classList).not.toContain('shadow-xl');
    expect(element.textContent).toContain('users.description');
  });

  it('should navigate to the plugin and highlight its link', async () => {
    await click(menuLinks()[1]);

    expect(TestBed.inject(Router).url).toBe('/reports');
    expect(menuLinks()[1].classList).toContain('bg-highlight');
    expect(menuLinks()[0].classList).not.toContain('bg-highlight');
  });

  it('should log out right away', async () => {
    await click(element.querySelector<HTMLElement>('nav i.pi-sign-out')!.closest('button')!);

    expect(authService.logout).toHaveBeenCalledOnce();
  });

  describe('settings', () => {
    it('should hide the settings menu when the user cannot open any core page', () => {
      expect(settingsButton()).toBeNull();
      expect(element.textContent).not.toContain('core.components.sidebar.settings');
    });

    it('should hide the settings menu when the account is not loaded', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);

      account.set(null);
      await fixture.whenStable();

      expect(settingsButton()).toBeNull();
    });

    it('should show the settings menu closed after the plugins', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);

      expect(settingsButton()!.textContent).toContain('core.components.sidebar.settings');
      expect(settingsButton()!.getAttribute('aria-expanded')).toBe('false');
      expect(settingsLinks()).toHaveLength(0);
      expect(menuLinks().map((link) => link.getAttribute('href'))).toEqual(['/users', '/reports']);
    });

    it('should open the submenu with the allowed core pages and close it again', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);

      await click(settingsButton()!);

      expect(settingsButton()!.getAttribute('aria-expanded')).toBe('true');
      expect(settingsLinks().map((link) => link.getAttribute('href'))).toEqual(['/roles']);
      expect(settingsLinks()[0].textContent).toContain('core.pages.role-list.title');
      expect(settingsLinks()[0].querySelector('i')!.className).toContain('pi-shield');

      await click(settingsButton()!);

      expect(settingsButton()!.getAttribute('aria-expanded')).toBe('false');
      expect(settingsLinks()).toHaveLength(0);
    });

    it('should open the submenu when the current page is a core page', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);

      await TestBed.inject(Router).navigateByUrl('/roles');
      await fixture.whenStable();

      expect(settingsButton()!.getAttribute('aria-expanded')).toBe('true');
      expect(settingsLinks()[0].classList).toContain('bg-highlight');
      expect(settingsButton()!.classList).not.toContain('bg-highlight');
    });

    it('should highlight the settings menu when it is closed on a core page', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);
      await TestBed.inject(Router).navigateByUrl('/roles');
      await fixture.whenStable();

      await click(settingsButton()!);

      expect(settingsLinks()).toHaveLength(0);
      expect(settingsButton()!.classList).toContain('bg-highlight');
    });

    it('should navigate to the core page chosen in the submenu', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);
      await click(settingsButton()!);

      await click(settingsLinks()[0]);

      expect(TestBed.inject(Router).url).toBe('/roles');
    });

    it('should show only the icon and hide the submenu when it is collapsed', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);
      await click(settingsButton()!);

      await click(toggleButton());

      expect(settingsButton()!.textContent!.trim()).toBe('');
      expect(settingsButton()!.querySelector('i.pi-cog')).not.toBeNull();
      expect(settingsLinks()).toHaveLength(0);
    });

    it('should float the sidebar open with the submenu when clicked while collapsed', async () => {
      await grantPermissions(CorePermissions.ROLE_MANAGEMENT);
      await click(toggleButton());

      await click(settingsButton()!);

      expect(nav().classList).toContain('w-64');
      expect(nav().classList).toContain('shadow-xl');
      expect(settingsLinks().map((link) => link.getAttribute('href'))).toEqual(['/roles']);
    });
  });
});
