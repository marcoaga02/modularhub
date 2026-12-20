import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Language } from 'app/core/api/generated';
import {
  getTranslation,
  injectCurrentLang,
  languagesCurrentFirst,
} from 'app/core/utils/functions/language.utils';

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

describe('languagesCurrentFirst', () => {
  it('should put the current language first', () => {
    expect(languagesCurrentFirst([Language.En, Language.It], 'it')).toEqual([
      Language.It,
      Language.En,
    ]);
  });

  it('should keep the order when the current language is already first', () => {
    expect(languagesCurrentFirst([Language.En, Language.It], 'en')).toEqual([
      Language.En,
      Language.It,
    ]);
  });

  it('should keep the order for an unknown language', () => {
    expect(languagesCurrentFirst([Language.En, Language.It], 'fr')).toEqual([
      Language.En,
      Language.It,
    ]);
  });

  it('should not modify the given languages', () => {
    const languages = [Language.En, Language.It];

    languagesCurrentFirst(languages, 'it');

    expect(languages).toEqual([Language.En, Language.It]);
  });
});

describe('getTranslation', () => {
  const english = { language: Language.En, name: 'Operators' };
  const italian = { language: Language.It, name: 'Operatori' };

  it('should return the translation in the given language', () => {
    expect(getTranslation([english, italian], Language.It)).toBe(italian);
  });

  it('should fall back to the default language when the given one is missing', () => {
    expect(getTranslation([italian, english], 'fr')).toBe(english);
  });

  it('should fall back to the first translation when the default language is missing too', () => {
    expect(getTranslation([italian], 'fr')).toBe(italian);
  });

  it('should return undefined when there are no translations', () => {
    expect(getTranslation([], Language.En)).toBeUndefined();
  });
});
