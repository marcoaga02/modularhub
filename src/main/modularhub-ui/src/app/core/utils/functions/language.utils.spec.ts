import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';

@Component({ template: '' })
class HostComponent {
  readonly currentLang = injectCurrentLang();
}

describe('injectCurrentLang', () => {
  let translateService: TranslateService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    translateService = TestBed.inject(TranslateService);
    translateService.setTranslation('it', {});
    translateService.setTranslation('en', {});
  });

  it('should start from the language in use', () => {
    translateService.use('it');

    expect(TestBed.createComponent(HostComponent).componentInstance.currentLang()).toBe('it');
  });

  it('should follow the language changes', () => {
    translateService.use('it');
    const host = TestBed.createComponent(HostComponent).componentInstance;

    translateService.use('en');

    expect(host.currentLang()).toBe('en');
  });
});
