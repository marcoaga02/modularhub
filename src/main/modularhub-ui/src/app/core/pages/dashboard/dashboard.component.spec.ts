import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { DashboardComponent } from 'app/core/pages/dashboard/dashboard.component';
import { CorePermissions } from 'app/core/utils/constants/permissions';

describe('DashboardComponent', () => {
  async function settingsButtons(permissions: string[]) {
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        provideRouter([]),
        provideTranslateService({ lang: 'en' }),
        { provide: PluginService, useValue: { plugins: signal([]).asReadonly() } },
        {
          provide: AccountService,
          useValue: {
            account: signal({ firstName: 'Mario', permissions }).asReadonly(),
            hasPermission: (permission: string) => permissions.includes(permission),
          },
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(DashboardComponent);
    await fixture.whenStable();
    return fixture.debugElement.queryAll(By.directive(Button));
  }

  it('should show the settings button when the user can open a core page', async () => {
    expect(await settingsButtons([CorePermissions.ROLE_MANAGEMENT])).toHaveLength(1);
  });

  it('should hide the settings button when the user cannot open any core page', async () => {
    expect(await settingsButtons(['OTHER'])).toHaveLength(0);
  });
});
