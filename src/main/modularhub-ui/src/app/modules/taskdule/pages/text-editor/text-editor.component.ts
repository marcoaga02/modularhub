import { NgTemplateOutlet } from '@angular/common';
import {
  booleanAttribute,
  Component,
  computed,
  input,
  linkedSignal,
  output,
  untracked,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { AutoFocus } from 'primeng/autofocus';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Textarea } from 'primeng/textarea';

@Component({
  selector: 'app-text-editor',
  imports: [
    NgTemplateOutlet,
    FormsModule,
    TranslatePipe,
    AutoFocus,
    Button,
    InputText,
    Message,
    Textarea,
  ],
  templateUrl: './text-editor.component.html',
  host: { class: 'flex min-h-0 flex-col' },
})
export class TextEditorComponent {
  readonly value = input.required<string>();
  readonly label = input.required<string>();
  readonly maxLength = input.required<number>();
  readonly saving = input(false);
  readonly multiline = input(false, { transform: booleanAttribute });
  readonly required = input(false, { transform: booleanAttribute });
  readonly validate = input<(text: string) => string | undefined>();
  readonly save = output<string>();
  readonly cancelled = output<void>();

  protected readonly draft = linkedSignal(() => untracked(this.value));

  private readonly text = computed(() => this.draft().trim());
  readonly hasChanges = computed(() => this.text() !== this.value());
  protected readonly error = computed(() =>
    this.required() && !this.text()
      ? 'modules.taskdule.pages.task-form.errors.required'
      : this.validate()?.(this.text()),
  );
  protected readonly canSave = computed(() => this.hasChanges() && !this.error() && !this.saving());

  protected onSubmit() {
    if (this.canSave()) {
      this.save.emit(this.text());
    }
  }

  protected onEscape() {
    if (!this.saving()) {
      this.cancelled.emit();
    }
  }
}
