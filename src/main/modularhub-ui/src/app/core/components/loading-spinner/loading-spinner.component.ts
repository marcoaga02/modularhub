import { Component } from '@angular/core';
import { ProgressSpinner } from 'primeng/progressspinner';

@Component({
  selector: 'app-loading-spinner',
  imports: [ProgressSpinner],
  templateUrl: './loading-spinner.component.html',
  host: { class: 'flex justify-center p-10' },
})
export class LoadingSpinnerComponent {}
