import { Component, DOCUMENT, inject } from '@angular/core';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';

@Component({
  selector: 'app-startup-error',
  imports: [LoadErrorComponent],
  templateUrl: './startup-error.component.html',
  host: { class: 'block p-6' },
})
export class StartupErrorComponent {
  private readonly document = inject(DOCUMENT);

  protected onRetry() {
    this.document.location.reload();
  }
}
