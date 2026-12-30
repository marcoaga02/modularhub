import { Component, computed, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import {
  ROLE_TEXT_MAX_LENGTHS,
  RoleTextsGroup,
} from 'app/core/components/role-texts/role-texts.utils';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { LANGUAGES } from 'app/core/utils/constants/languages';
import { injectCurrentLang, languagesCurrentFirst } from 'app/core/utils/functions/language.utils';

/** Fields for the name and the description of a role in every language, the current one first. */
@Component({
  selector: 'app-role-texts',
  imports: [ReactiveFormsModule, TranslatePipe, InputText, Message, SectionTitleComponent],
  templateUrl: './role-texts.component.html',
  host: { class: 'flex flex-col gap-4' },
})
export class RoleTextsComponent {
  private readonly currentLang = injectCurrentLang();

  readonly texts = input.required<RoleTextsGroup>();

  protected readonly maxLengths = ROLE_TEXT_MAX_LENGTHS;

  protected readonly languages = computed(() =>
    languagesCurrentFirst(LANGUAGES, this.currentLang()),
  );

  protected isMissing(language: string, field: 'name' | 'description'): boolean {
    const control = this.texts().controls[language].controls[field];
    return control.touched && control.hasError('required');
  }
}
