import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandlerFn,
  HttpRequest,
  HttpStatusCode,
} from '@angular/common/http';
import { Observable, retry, throwError, timer } from 'rxjs';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';

const NETWORK_ERROR = 0;

const TRANSIENT_STATUSES: readonly number[] = [
  NETWORK_ERROR,
  HttpStatusCode.BadGateway,
  HttpStatusCode.ServiceUnavailable,
  HttpStatusCode.GatewayTimeout,
];

/**
 * Retries the GET requests that fail because the server is temporarily unreachable. It must be the
 * last interceptor, so that the others see only the final outcome.
 */
export function retryInterceptor(
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
): Observable<HttpEvent<unknown>> {
  if (req.method !== 'GET') {
    return next(req);
  }

  return next(req).pipe(
    retry({
      count: MAX_RETRY_ATTEMPTS,
      delay: (error: HttpErrorResponse) =>
        TRANSIENT_STATUSES.includes(error.status) ? timer(RETRY_DELAY_MS) : throwError(() => error),
    }),
  );
}
