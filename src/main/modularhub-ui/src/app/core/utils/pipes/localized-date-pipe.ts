import { inject, Pipe, PipeTransform } from '@angular/core';
import { DatePipe } from '@angular/common';
import { TranslateService } from '@ngx-translate/core';

/** Formats dates with the locale of the current UI language. */
@Pipe({
  name: 'localizedDate',
  pure: false,
})
export class LocalizedDatePipe implements PipeTransform {
  private readonly translateService = inject(TranslateService);

  transform(value: string | number | Date, format = 'medium'): string | null {
    const currentLang = this.translateService.getCurrentLang();

    const datePipe = new DatePipe(currentLang);
    return datePipe.transform(value, format);
  }
}
