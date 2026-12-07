import { TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { RoleListComponent } from 'app/core/pages/role-list/role-list.component';

describe('RoleListComponent', () => {
  it('should show the page title', async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    const fixture = TestBed.createComponent(RoleListComponent);
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('h1').textContent.trim()).toBe(
      'core.pages.role-list.title',
    );
  });
});
