import { Component, computed, input, linkedSignal, model, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { AutoFocus } from 'primeng/autofocus';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Tooltip } from 'primeng/tooltip';
import { Language } from 'app/core/api/generated';
import { LANGUAGES } from 'app/core/utils/constants/languages';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { injectCurrentLang, languagesCurrentFirst } from 'app/core/utils/functions/language.utils';
import {
  StateNames,
  StateNamesErrors,
} from 'app/modules/taskdule/pages/default-workflow/default-workflow.utils';

@Component({
  selector: 'app-default-workflow-state-names',
  imports: [
    FormsModule,
    TranslatePipe,
    AutoFocus,
    InputText,
    Message,
    Tooltip,
    ClickToEditDirective,
  ],
  templateUrl: './default-workflow-state-names.component.html',
  host: { class: 'flex flex-col divide-y rounded-lg border' },
})
export class DefaultWorkflowStateNamesComponent {
  private readonly currentLang = injectCurrentLang();

  readonly names = model.required<StateNames>();
  readonly errors = input<StateNamesErrors>({});
  readonly readonly = input(false);
  readonly edit = output<void>();

  protected readonly languages = computed(() =>
    languagesCurrentFirst(LANGUAGES, this.currentLang()),
  );

  protected readonly focusedLanguage = linkedSignal(() => this.languages()[0]);

  protected onNameClick(language: Language) {
    this.focusedLanguage.set(language);
    this.edit.emit();
  }

  protected onNameChange(language: Language, name: string) {
    this.names.update((names) => ({ ...names, [language]: name }));
  }
}
