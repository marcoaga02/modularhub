import { inject, Signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { TranslateService } from '@ngx-translate/core';
import { map } from 'rxjs';

/** Current UI language as a signal. Must be called in an injection context. */
export function injectCurrentLang(): Signal<string> {
  const translateService = inject(TranslateService);

  return toSignal(translateService.onLangChange.pipe(map(({ lang }) => lang)), {
    initialValue: translateService.getCurrentLang(),
  });
}
