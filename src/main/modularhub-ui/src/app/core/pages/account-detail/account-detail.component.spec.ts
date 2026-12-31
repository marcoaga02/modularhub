import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogRef } from 'primeng/dynamicdialog';
import { Select } from 'primeng/select';
import { Observable, of, Subject } from 'rxjs';
import { Mock } from 'vitest';
import {
  Account,
  AccountPreferencesUpdate,
  AccountPreferencesResponse,
  Language,
} from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { AuthService } from 'app/core/auth/auth.service';
import { AccountDetailComponent } from 'app/core/pages/account-detail/account-detail.component';

describe('AccountDetailComponent', () => {
  const CLOSE = 'general.button.label.close';
  const CHANGE_PASSWORD = 'core.pages.account-detail.change-password.label';

  const account: Account = {
    identityId: 'identity-id',
    email: 'mario@test.it',
    username: 'mario.rossi',
    firstName: 'Mario',
    lastName: 'Rossi',
    admin: false,
    permissions: [],
    preferences: { language: Language.It },
  };

  let fixture: ComponentFixture<AccountDetailComponent>;
  let accountService: {
    account: ReturnType<typeof signal<Account | null>>;
    updateCurrentAccountPreferences: Mock<
      (request: AccountPreferencesUpdate) => Observable<AccountPreferencesResponse>
    >;
  };
  let authService: { changePassword: Mock<() => void> };
  let closed: Mock<() => void>;

  beforeEach(async () => {
    accountService = {
      account: signal<Account | null>(account),
      updateCurrentAccountPreferences: vi.fn().mockReturnValue(of({ language: Language.En })),
    };
    authService = { changePassword: vi.fn() };
    const ref = new DynamicDialogRef();
    closed = vi.fn();
    ref.onClose.subscribe(closed);

    await TestBed.configureTestingModule({
      imports: [AccountDetailComponent],
      providers: [
        provideTranslateService(),
        { provide: AccountService, useValue: accountService },
        { provide: AuthService, useValue: authService },
        { provide: DynamicDialogRef, useValue: ref },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AccountDetailComponent);
    await fixture.whenStable();
  });

  function languageModel(): NgModel {
    return fixture.debugElement.query(By.directive(NgModel)).injector.get(NgModel);
  }

  function languageSelect(): Select {
    return fixture.debugElement.query(By.directive(Select)).componentInstance;
  }

  async function chooseLanguage(language: Language) {
    languageModel().viewToModelUpdate(language);
    await fixture.whenStable();
  }

  function button(name: string): Button {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((b) => b.label === name || b.ariaLabel === name)!;
  }

  describe('language', () => {
    it('should show the language of the account', () => {
      expect(languageModel().model).toBe(Language.It);
    });

    it('should save the language as soon as it is chosen', async () => {
      await chooseLanguage(Language.En);

      expect(accountService.updateCurrentAccountPreferences).toHaveBeenCalledWith({
        language: Language.En,
      });
      expect(languageModel().model).toBe(Language.En);
    });

    it('should disable the language while it is being saved', async () => {
      const response = new Subject<AccountPreferencesResponse>();
      accountService.updateCurrentAccountPreferences.mockReturnValue(response);

      await chooseLanguage(Language.En);

      expect(languageSelect().disabled()).toBe(true);

      response.next({ language: Language.En });
      response.complete();
      await fixture.whenStable();

      expect(languageSelect().disabled()).toBe(false);
    });

    it('should go back to the previous language when the save fails', async () => {
      const response = new Subject<AccountPreferencesResponse>();
      accountService.updateCurrentAccountPreferences.mockReturnValue(response);
      await chooseLanguage(Language.En);

      response.error(new Error('unavailable'));
      await fixture.whenStable();

      expect(languageModel().model).toBe(Language.It);
      expect(languageSelect().disabled()).toBe(false);
    });
  });

  describe('actions', () => {
    it('should close the dialog', async () => {
      button(CLOSE).onClick.emit(new MouseEvent('click'));

      expect(closed).toHaveBeenCalledOnce();
    });

    it('should start the password change', async () => {
      button(CHANGE_PASSWORD).onClick.emit(new MouseEvent('click'));

      expect(authService.changePassword).toHaveBeenCalledOnce();
    });
  });
});
