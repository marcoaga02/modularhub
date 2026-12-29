import { Directive, DOCUMENT, inject, output } from '@angular/core';

@Directive({
  selector: '[appClickToEdit]',
  host: {
    role: 'button',
    tabindex: '0',
    class:
      '-mx-2 cursor-text rounded-lg border border-transparent px-2 py-1 hover:border-content-border hover:bg-content',
    '(click)': 'onClick()',
    '(keydown.enter)': 'onEnter($event)',
  },
})
export class ClickToEditDirective {
  private readonly document = inject(DOCUMENT);

  readonly appClickToEdit = output<void>();

  protected onClick() {
    if (this.document.getSelection()?.isCollapsed ?? true) {
      this.appClickToEdit.emit();
    }
  }

  protected onEnter(event: Event) {
    event.preventDefault();
    this.appClickToEdit.emit();
  }
}
