import { TestBed } from '@angular/core/testing';
import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';
import { Mock } from 'vitest';
import { MessageService } from 'primeng/api';
import {
  DEFAULT_ERROR_CODE,
  errorHandlerInterceptor,
} from 'app/core/api/interceptors/error-handler.interceptor';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { provideTranslateHttpLoader } from '@ngx-translate/http-loader';
import { AccountApiService, ApiError, Language } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { AuthService } from 'app/core/auth/auth.service';
import { NotificationService } from 'app/core/utils/services/notification.service';

describe('errorHandlerInterceptor', () => {
  const url = 'http://test/api/resource';
  const badRequest = { status: 400, statusText: 'Bad Request' };

  let http: HttpClient;
  let httpTesting: HttpTestingController;
  let notifications: { error: Mock };
  let authService: { login: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    authService = { login: vi.fn() };
    notifications = { error: vi.fn() };

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorHandlerInterceptor])),
        provideHttpClientTesting(),
        { provide: NotificationService, useValue: notifications },
        { provide: AuthService, useValue: authService },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  function failWith(body: ApiError | null, options = badRequest): Promise<unknown> {
    const result = firstValueFrom(http.get(url)).catch((error: unknown) => error);
    httpTesting.expectOne(url).flush(body, options);
    return result;
  }

  it('should show the error code of the response with the invalid fields', async () => {
    await failWith({
      timestamp: '2026-01-01T00:00:00Z',
      errorCode: 'exception.validation',
      params: { fields: ['email', 'username'] },
    });

    expect(notifications.error).toHaveBeenCalledExactlyOnceWith('exception.validation', {
      fields: 'email, username',
    });
  });

  it('should pass the other params of the error to its message', async () => {
    await failWith({
      timestamp: '2026-01-01T00:00:00Z',
      errorCode: 'exception.model.project.already-exists.code',
      params: { value: 'WEB' },
    });

    expect(notifications.error).toHaveBeenCalledExactlyOnceWith(
      'exception.model.project.already-exists.code',
      { value: 'WEB', fields: undefined },
    );
  });

  it('should show no invalid fields when the field list is empty', async () => {
    await failWith({
      timestamp: '2026-01-01T00:00:00Z',
      errorCode: 'exception.validation',
      params: { fields: [] },
    });

    expect(notifications.error).toHaveBeenCalledExactlyOnceWith('exception.validation', {
      fields: undefined,
    });
  });

  it('should show the default error code when the response has no body', async () => {
    await failWith(null, { status: 500, statusText: 'Server Error' });

    expect(notifications.error).toHaveBeenCalledExactlyOnceWith(DEFAULT_ERROR_CODE, {
      fields: undefined,
    });
  });

  it('should rethrow the error to the caller', async () => {
    const error = await failWith(null, { status: 503, statusText: 'Service Unavailable' });

    expect(error).toBeInstanceOf(HttpErrorResponse);
    expect((error as HttpErrorResponse).status).toBe(503);
  });

  it('should not show any message when the request succeeds', async () => {
    const result = firstValueFrom(http.get(url));
    httpTesting.expectOne(url).flush({});
    await result;

    expect(notifications.error).not.toHaveBeenCalled();
  });

  it('should send the user back to the login instead of showing an error when unauthorized', async () => {
    const error = await failWith(null, { status: 401, statusText: 'Unauthorized' });

    expect(authService.login).toHaveBeenCalledOnce();
    expect(notifications.error).not.toHaveBeenCalled();
    expect(error).toBeInstanceOf(HttpErrorResponse);
  });
});

describe('errorHandlerInterceptor while the account service is being created', () => {
  it('should let the translations of the default language be loaded', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorHandlerInterceptor])),
        provideHttpClientTesting(),
        provideTranslateService({
          loader: provideTranslateHttpLoader({ prefix: './i18n/', suffix: '.json' }),
          lang: Language.En,
        }),
        MessageService,
        { provide: AccountApiService, useValue: {} },
        { provide: AuthService, useValue: {} },
      ],
    });

    TestBed.inject(AccountService);

    TestBed.inject(HttpTestingController).expectOne('./i18n/en.json').flush({ greeting: 'Hello' });

    expect(TestBed.inject(TranslateService).instant('greeting')).toBe('Hello');
  });
});
