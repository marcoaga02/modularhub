import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { BehaviorSubject, Subject } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectGeneralComponent } from 'app/modules/taskdule/pages/project-general/project-general.component';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
  MEMBER_ROLE,
  SYSTEM_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectGeneralComponent', () => {
  const EDIT = 'general.button.label.edit';
  const DELETE = 'general.button.label.delete';
  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };
  const renamed = { ...project, name: 'Hub' };

  let fixture: ComponentFixture<ProjectGeneralComponent>;
  let route: { data: BehaviorSubject<{ project: ProjectResponse }> };
  let router: { navigate: ReturnType<typeof vi.fn>; navigateByUrl: ReturnType<typeof vi.fn> };
  let confirmed: Subject<ProjectResponse>;
  let projectDialogs: { edit: ReturnType<typeof vi.fn>; delete: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    route = { data: new BehaviorSubject({ project }) };
    router = { navigate: vi.fn(), navigateByUrl: vi.fn() };
    confirmed = new Subject();
    projectDialogs = {
      edit: vi.fn().mockReturnValue(confirmed),
      delete: vi.fn().mockReturnValue(confirmed),
    };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ActivatedRoute, useValue: route },
        { provide: Router, useValue: router },
        { provide: ProjectDialogsService, useValue: projectDialogs },
      ],
    });
    fixture = TestBed.createComponent(ProjectGeneralComponent);
    await fixture.whenStable();
  });

  function click(label: string) {
    fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((button) => button.label === label)!
      .onClick.emit(new MouseEvent('click'));
  }

  it('should reload the project of the route only once it is edited', () => {
    click(EDIT);
    expect(projectDialogs.edit).toHaveBeenCalledWith(project);
    expect(router.navigate).not.toHaveBeenCalled();

    confirmed.next(renamed);

    expect(router.navigate).toHaveBeenCalledWith([], {
      relativeTo: route,
      onSameUrlNavigation: 'reload',
    });
  });

  it('should edit the reloaded project', async () => {
    route.data.next({ project: renamed });
    await fixture.whenStable();

    click(EDIT);

    expect(projectDialogs.edit).toHaveBeenCalledWith(renamed);
  });

  it.each([MEMBER_ROLE, SYSTEM_ROLE])(
    'should offer the deletion only to the admin role',
    async (role) => {
      route.data.next({ project: { ...project, role } });
      await fixture.whenStable();

      const labels = fixture.debugElement
        .queryAll(By.directive(Button))
        .map((debug) => (debug.componentInstance as Button).label);
      expect(labels).toEqual([EDIT]);
    },
  );

  it('should go to the project list only once the project is deleted', () => {
    click(DELETE);
    expect(projectDialogs.delete).toHaveBeenCalledWith(project);
    expect(router.navigateByUrl).not.toHaveBeenCalled();

    confirmed.next(project);

    expect(router.navigateByUrl).toHaveBeenCalledWith('/taskdule');
  });
});
