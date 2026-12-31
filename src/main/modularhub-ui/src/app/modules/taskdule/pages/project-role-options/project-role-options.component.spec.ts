import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { RadioButton } from 'primeng/radiobutton';
import { Observable, of, Subject } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { LoadingSpinnerComponent } from 'app/core/components/loading-spinner/loading-spinner.component';
import { ProjectRoleResponse } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import { ProjectRoleOptionsComponent } from 'app/modules/taskdule/pages/project-role-options/project-role-options.component';
import {
  ADMIN_ROLE_RESPONSE,
  MEMBER_ROLE_RESPONSE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectRoleOptionsComponent', () => {
  let fixture: ComponentFixture<ProjectRoleOptionsComponent>;

  function createComponent(roles: Observable<ProjectRoleResponse[]>) {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService({ lang: 'en' }),
        { provide: ProjectRoleService, useValue: { getRoles: () => roles } },
      ],
    });
    fixture = TestBed.createComponent(ProjectRoleOptionsComponent);
    fixture.componentRef.setInput('control', new FormControl<UUID | null>(null));
    fixture.componentRef.setInput('canAssignAdmin', true);
  }

  function offeredIds(): UUID[] {
    return fixture.debugElement
      .queryAll(By.directive(RadioButton))
      .map((debug) => (debug.componentInstance as RadioButton).value);
  }

  function isLoading(): boolean {
    return fixture.debugElement.query(By.directive(LoadingSpinnerComponent)) !== null;
  }

  it('should offer the project roles', async () => {
    createComponent(of([ADMIN_ROLE_RESPONSE, MEMBER_ROLE_RESPONSE]));
    await fixture.whenStable();

    expect(offeredIds()).toEqual([ADMIN_ROLE_RESPONSE.id, MEMBER_ROLE_RESPONSE.id]);
    expect(isLoading()).toBe(false);
  });

  it('should report when the roles cannot be loaded', () => {
    const roles = new Subject<ProjectRoleResponse[]>();
    const loadFailed = vi.fn();
    createComponent(roles);
    fixture.componentInstance.loadFailed.subscribe(loadFailed);

    roles.error(new Error('unavailable'));

    expect(loadFailed).toHaveBeenCalledOnce();
  });
});
