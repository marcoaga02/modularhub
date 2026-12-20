import { inject } from '@angular/core';
import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandlerFn,
  HttpRequest,
  HttpStatusCode,
} from '@angular/common/http';
import { catchError, Observable, throwError } from 'rxjs';
import { MessageService } from 'primeng/api';
import { ApiError } from 'app/core/api/generated';
import { AuthService } from 'app/core/auth/auth.service';

export const DEFAULT_ERROR_CODE = 'exception.internal.error';

/**
 * Shows every API error as a toast, translated with the params of the error, and starts a new
 * login on 401. The error is rethrown in both cases.
 */
export function errorHandlerInterceptor(
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
): Observable<HttpEvent<unknown>> {
  const messageService = inject(MessageService);
  const authService = inject(AuthService);

  return next(req).pipe(
    catchError((e: HttpErrorResponse) => {
      if (e.status === HttpStatusCode.Unauthorized) {
        authService.login();
        return throwError(() => e);
      }

      const error = e.error as ApiError | null;
      const errorCode = error?.errorCode ?? DEFAULT_ERROR_CODE;
      const invalidFields: unknown = error?.params?.['fields'];
      const fields =
        Array.isArray(invalidFields) && invalidFields.length ? invalidFields.join(', ') : undefined;

      messageService.add({
        severity: 'error',
        summary: 'general.error',
        detail: errorCode,
        data: { ...error?.params, fields },
      });
      return throwError(() => e);
    }),
  );
}
