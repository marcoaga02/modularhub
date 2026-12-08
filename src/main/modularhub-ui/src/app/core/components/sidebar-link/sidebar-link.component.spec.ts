import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import {
  MenuItem,
  SidebarLinkComponent,
} from 'app/core/components/sidebar-link/sidebar-link.component';

@Component({ template: '' })
class DummyComponent {}

@Component({
  imports: [SidebarLinkComponent],
  template: '<app-sidebar-link [item]="item" [expanded]="expanded()" />',
})
class HostComponent {
  readonly item: MenuItem = { path: 'roles', icon: 'pi pi-shield', label: 'roles.title' };
  readonly expanded = signal(true);
}

describe('SidebarLinkComponent', () => {
  let fixture: ComponentFixture<HostComponent>;
  let element: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([
          { path: 'roles', component: DummyComponent },
          { path: 'other', component: DummyComponent },
        ]),
      ],
    });
    fixture = TestBed.createComponent(HostComponent);
    element = fixture.nativeElement;
    await fixture.whenStable();
  });

  function link(): HTMLAnchorElement {
    return element.querySelector<HTMLAnchorElement>('a')!;
  }

  function activeDot(): HTMLElement | null {
    return link().querySelector<HTMLElement>('.bg-accent');
  }

  async function navigate(url: string) {
    await TestBed.inject(Router).navigateByUrl(url);
    await fixture.whenStable();
  }

  it('should link to the item path with its icon and label', () => {
    expect(link().getAttribute('href')).toBe('/roles');
    expect(link().querySelector('i')!.className).toBe('shrink-0 text-lg pi pi-shield');
    expect(link().textContent).toContain('roles.title');
  });

  it('should show only the icon when it is not expanded', async () => {
    fixture.componentInstance.expanded.set(false);
    await fixture.whenStable();

    expect(link().querySelector('i')).not.toBeNull();
    expect(link().textContent).not.toContain('roles.title');
  });

  it('should highlight the link and show the dot when its route is active', async () => {
    await navigate('/roles');

    expect(link().classList).toContain('bg-highlight');
    expect(activeDot()).not.toBeNull();
  });

  it('should not highlight the link when another route is active', async () => {
    await navigate('/other');

    expect(link().classList).not.toContain('bg-highlight');
    expect(activeDot()).toBeNull();
  });

  it('should hide the dot of the active link when it is not expanded', async () => {
    await navigate('/roles');

    fixture.componentInstance.expanded.set(false);
    await fixture.whenStable();

    expect(link().classList).toContain('bg-highlight');
    expect(activeDot()).toBeNull();
  });
});
