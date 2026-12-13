import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Plugin } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { SidebarComponent } from 'app/core/components/sidebar/sidebar.component';
import { SidebarLinkComponent } from 'app/core/components/sidebar-link/sidebar-link.component';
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

  let fixture: ComponentFixture<SidebarComponent>;

  async function render(permissions: string[], url = '/') {
    TestBed.configureTestingModule({
      imports: [SidebarComponent],
      providers: [
        provideTranslateService(),
        provideRouter([
          { path: 'users', component: DummyComponent },
          { path: 'roles', component: DummyComponent },
        ]),
        { provide: PluginService, useValue: { plugins: signal([usersPlugin]) } },
        { provide: AuthService, useValue: {} },
        { provide: AccountService, useValue: { account: signal({ permissions }) } },
      ],
    });
    await TestBed.inject(Router).navigateByUrl(url);

    fixture = TestBed.createComponent(SidebarComponent);
    await fixture.whenStable();
  }

  function linkPaths(): string[] {
    return fixture.debugElement
      .queryAll(By.directive(SidebarLinkComponent))
      .map((link) => (link.componentInstance as SidebarLinkComponent).item().path);
  }

  it('should open the settings submenu when the current page is a core page', async () => {
    await render([CorePermissions.ROLE_MANAGEMENT], '/roles');

    expect(linkPaths()).toEqual(['users', 'roles']);
  });

  it('should hide the settings when the user cannot open any core page', async () => {
    await render([], '/roles');

    expect(linkPaths()).toEqual(['users']);
  });
});
