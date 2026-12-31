import { TestBed } from '@angular/core/testing';
import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Mock } from 'vitest';
import { errorHandlerInterceptor } from 'app/core/api/interceptors/error-handler.interceptor';
import { retryInterceptor } from 'app/core/api/interceptors/retry.interceptor';
import { AuthService } from 'app/core/auth/auth.service';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { NotificationService } from 'app/core/utils/services/notification.service';

describe('retryInterceptor', () => {
  const url = 'http://test/api/resource';

  let http: HttpClient;
  let httpTesting: HttpTestingController;
  let notifications: { error: Mock };
  let received: unknown[];
  let errors: HttpErrorResponse[];

  beforeEach(() => {
    vi.useFakeTimers();
    notifications = { error: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorHandlerInterceptor, retryInterceptor])),
        provideHttpClientTesting(),
        { provide: NotificationService, useValue: notifications },
        { provide: AuthService, useValue: { login: vi.fn() } },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpTesting = TestBed.inject(HttpTestingController);
    received = [];
    errors = [];
  });

  afterEach(() => {
    vi.useRealTimers();
    httpTesting.verify();
  });

  function send(method: string) {
    http.request(method, url).subscribe({
      next: (body) => received.push(body),
      error: (error: HttpErrorResponse) => errors.push(error),
    });
  }

  function failWith(status: number) {
    const request = httpTesting.expectOne(url);
    if (status === 0) {
      request.error(new ProgressEvent('error'));
    } else {
      request.flush(null, { status, statusText: 'Error' });
    }
  }

  it.each([0, 502, 503, 504])('should repeat a GET that fails with status %i', (status) => {
    send('GET');
    failWith(status);
    httpTesting.expectNone(url);

    vi.advanceTimersByTime(RETRY_DELAY_MS);
    httpTesting.expectOne(url).flush('answer');

    expect(received).toEqual(['answer']);
    expect(errors).toEqual([]);
  });

  it('should give up after the last attempt and show the error once', () => {
    send('GET');
    failWith(503);

    for (let attempt = 0; attempt < MAX_RETRY_ATTEMPTS; attempt++) {
      expect(errors).toEqual([]);
      vi.advanceTimersByTime(RETRY_DELAY_MS);
      failWith(503);
    }

    expect(errors.map(({ status }) => status)).toEqual([503]);
    expect(notifications.error).toHaveBeenCalledOnce();
  });

  it.each([400, 401, 403, 404, 409, 500])('should not repeat a GET with status %i', (status) => {
    send('GET');
    failWith(status);

    vi.advanceTimersByTime(RETRY_DELAY_MS);

    httpTesting.expectNone(url);
    expect(errors.map((error) => error.status)).toEqual([status]);
  });

  it.each(['POST', 'PUT', 'DELETE'])('should never repeat a %s', (method) => {
    send(method);
    failWith(503);

    vi.advanceTimersByTime(RETRY_DELAY_MS);

    httpTesting.expectNone(url);
    expect(errors.map(({ status }) => status)).toEqual([503]);
  });
});
