import { inject, Signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { TranslateService } from '@ngx-translate/core';
import { map } from 'rxjs';
import { Language } from 'app/core/api/generated';
import { DEFAULT_LANGUAGE } from 'app/core/utils/constants/languages';

/** Current UI language as a signal. Must be called in an injection context. */
export function injectCurrentLang(): Signal<string> {
  const translateService = inject(TranslateService);

  return toSignal(translateService.onLangChange.pipe(map(({ lang }) => lang)), {
    initialValue: translateService.getCurrentLang(),
  });
}

/** Moves the current language to the front and keeps the order of the others. */
export function languagesCurrentFirst(languages: readonly Language[], current: string): Language[] {
  return [...languages].sort((a, b) => Number(b === current) - Number(a === current));
}

/**
 * Translation in the given language, falling back to the default language and then to the first one
 * available.
 */
export function getTranslation<T extends { language: string }>(
  translations: T[],
  language: string,
): T | undefined {
  return (
    translations.find((translation) => translation.language === language) ??
    translations.find((translation) => translation.language === DEFAULT_LANGUAGE) ??
    translations.at(0)
  );
}
