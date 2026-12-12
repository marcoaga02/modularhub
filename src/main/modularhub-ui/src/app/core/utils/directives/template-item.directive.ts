import { Directive, Input } from '@angular/core';

interface TemplateItemContext<Titem extends object> {
  $implicit: Titem;
}

/** Types the `let-` variables of an `ng-template` after the items it renders. */
@Directive({
  selector: '[appTemplateItem]',
})
export class TemplateItemDirective<Titem extends object> {
  @Input('appTemplateItem') items!: Titem[];

  static ngTemplateContextGuard<TContextItem extends object>(
    dir: TemplateItemDirective<TContextItem>,
    ctx: unknown,
  ): ctx is TemplateItemContext<TContextItem> {
    return true;
  }
}
