import { TestBed } from '@angular/core/testing';
import { MessageService, ToastMessageOptions } from 'primeng/api';
import { NotificationService } from 'app/core/utils/services/notification.service';

describe('NotificationService', () => {
  let service: NotificationService;
  let messages: ToastMessageOptions[];

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [MessageService] });
    messages = [];
    TestBed.inject(MessageService).messageObserver.subscribe((message) =>
      messages.push(...[message].flat()),
    );
    service = TestBed.inject(NotificationService);
  });

  it('should show a success message with its key and params', () => {
    service.success('members.added', { count: 2 });

    expect(messages).toEqual([
      { severity: 'success', detail: 'members.added', data: { count: 2 } },
    ]);
  });

  it('should show an error message with its title, key and params', () => {
    service.error('exception.validation', { fields: 'email' });

    expect(messages).toEqual([
      {
        severity: 'error',
        summary: 'general.error',
        detail: 'exception.validation',
        data: { fields: 'email' },
      },
    ]);
  });
});
