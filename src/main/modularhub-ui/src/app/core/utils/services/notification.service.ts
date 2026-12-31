import { inject, Injectable } from '@angular/core';
import { MessageService } from 'primeng/api';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly messageService = inject(MessageService);

  /** Shows a success toast with the text of the key, translated with the params. */
  success(messageKey: string, params?: Record<string, unknown>): void {
    this.messageService.add({ severity: 'success', detail: messageKey, data: params });
  }

  /** Shows an error toast with the text of the key, translated with the params. */
  error(messageKey: string, params?: Record<string, unknown>): void {
    this.messageService.add({
      severity: 'error',
      summary: 'general.error',
      detail: messageKey,
      data: params,
    });
  }
}
