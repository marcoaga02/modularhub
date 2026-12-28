import { PlatformLocation } from '@angular/common';
import { MOCK_PLATFORM_LOCATION_CONFIG, MockPlatformLocation } from '@angular/common/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { ConfirmationService, ToastMessageOptions, MessageService } from 'primeng/api';
import { DialogService } from 'primeng/dynamicdialog';
import { AuthService } from 'app/core/auth/auth.service';
import { App } from './app';

describe('App', () => {
  async function render(url: string): Promise<ToastMessageOptions[]> {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        MessageService,
        ConfirmationService,
        DialogService,
        { provide: AuthService, useValue: {} },
        { provide: PlatformLocation, useClass: MockPlatformLocation },
        { provide: MOCK_PLATFORM_LOCATION_CONFIG, useValue: { startUrl: url } },
      ],
    });
    const messages: ToastMessageOptions[] = [];
    TestBed.inject(MessageService).messageObserver.subscribe((message) =>
      messages.push(...[message].flat()),
    );

    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    return messages;
  }

  it('should confirm the password update when coming back from the identity provider', async () => {
    const messages = await render(
      'http://localhost/users?kc_action=UPDATE_PASSWORD&kc_action_status=success',
    );

    expect(messages).toEqual([{ severity: 'success', detail: 'core.auth.password-updated' }]);
  });

  it('should not confirm anything when the password update was cancelled', async () => {
    const messages = await render(
      'http://localhost/users?kc_action=UPDATE_PASSWORD&kc_action_status=cancelled',
    );

    expect(messages).toEqual([]);
  });
});
