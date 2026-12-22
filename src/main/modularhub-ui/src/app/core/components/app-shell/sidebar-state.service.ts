import { Injectable, signal } from '@angular/core';

/** Sidebar pin state shared by the app shells, kept while moving between apps. */
@Injectable({
  providedIn: 'root',
})
export class SidebarStateService {
  readonly isPinned = signal(true);
}
