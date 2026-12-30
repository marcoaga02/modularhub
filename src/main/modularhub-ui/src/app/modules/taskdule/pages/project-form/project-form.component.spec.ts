import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import {
  ProjectFormComponent,
  ProjectFormConfig,
} from 'app/modules/taskdule/pages/project-form/project-form.component';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectFormComponent', () => {
  const CREATE = 'modules.taskdule.pages.project-form.create';
  const SAVE = 'general.button.label.save';
  const CANCEL = 'general.button.label.cancel';

  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'Sito personale',
    code: 'SP',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };
  const edited: ProjectResponse = { ...project, description: 'Portfolio' };

  let fixture: ComponentFixture<ProjectFormComponent>;
  let ref: DynamicDialogRef;
  let closedWith: unknown[];
  let projectService: {
    createProject: ReturnType<typeof vi.fn>;
    updateProject: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    projectService = {
      createProject: vi.fn().mockReturnValue(of(project)),
      updateProject: vi.fn().mockReturnValue(of(edited)),
    };
  });

  async function setUp(data: ProjectFormConfig = {}) {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: DynamicDialogConfig, useValue: { data } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: ProjectService, useValue: projectService },
      ],
    });
    fixture = TestBed.createComponent(ProjectFormComponent);
    await fixture.whenStable();
  }

  function form(): FormGroup {
    return fixture.debugElement
      .query(By.directive(FormGroupDirective))
      .injector.get(FormGroupDirective).form;
  }

  async function typeIn(field: string, text: string) {
    const control = form().get(field)!;
    control.markAsDirty();
    control.setValue(text);
    await fixture.whenStable();
  }

  function button(label: string): Button {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label)!;
  }

  async function click(label: string) {
    button(label).onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  describe('code', () => {
    beforeEach(() => setUp());

    it('should suggest the code from the name', async () => {
      await typeIn('name', 'Sito personale');

      expect(form().value.code).toBe('SP');
    });

    it('should stop suggesting the code once it is edited by hand', async () => {
      await typeIn('name', 'Sito');
      await typeIn('code', 'WEB');

      await typeIn('name', 'Sito personale');

      expect(form().value.code).toBe('WEB');
    });

    it('should turn the typed code to upper case without spaces', async () => {
      await typeIn('code', 'we b_2');

      expect(form().value.code).toBe('WEB_2');
    });
  });

  describe('save', () => {
    beforeEach(() => setUp());

    it('should create the project and close with it', async () => {
      await typeIn('name', ' Sito personale ');
      await typeIn('description', ' Portfolio ');

      await click(CREATE);

      expect(projectService.createProject).toHaveBeenCalledWith({
        name: 'Sito personale',
        code: 'SP',
        description: 'Portfolio',
      });
      expect(closedWith).toEqual([project]);
    });

    it('should not create the project when the form is invalid', async () => {
      await typeIn('name', 'Sito');
      await typeIn('code', '1A');

      await click(CREATE);

      expect(projectService.createProject).not.toHaveBeenCalled();
      expect(form().get('code')!.touched).toBe(true);
    });

    it('should not create the project when the name is blank', async () => {
      await typeIn('code', 'SP');
      await typeIn('name', '   ');

      await click(CREATE);

      expect(projectService.createProject).not.toHaveBeenCalled();
    });

    it('should stay open and allow to create again when the project cannot be created', async () => {
      projectService.createProject.mockReturnValue(throwError(() => new Error('conflict')));
      await typeIn('name', 'Sito personale');

      await click(CREATE);

      expect(closedWith).toEqual([]);
      expect(button(CREATE).loading).toBe(false);
    });
  });

  describe('cancel', () => {
    beforeEach(() => setUp());

    it('should close without asking even when something was typed', async () => {
      await typeIn('name', 'Sito');

      await click(CANCEL);

      expect(closedWith).toEqual([undefined]);
    });
  });

  describe('edit', () => {
    beforeEach(() => setUp({ project: edited }));

    it('should keep the code of the project when the name changes', async () => {
      await typeIn('name', 'Homelab');

      expect(form().getRawValue().code).toBe('SP');
    });

    it('should allow to save only while something really changed', async () => {
      expect(button(SAVE).disabled).toBe(true);

      await typeIn('description', 'Blog');
      expect(button(SAVE).disabled).toBe(false);

      await typeIn('description', 'Portfolio');
      expect(button(SAVE).disabled).toBe(true);
    });

    it('should update the project without the code and close with it', async () => {
      await typeIn('name', ' Sito ');

      await click(SAVE);

      expect(projectService.updateProject).toHaveBeenCalledWith(project.id, {
        name: 'Sito',
        description: 'Portfolio',
      });
      expect(projectService.createProject).not.toHaveBeenCalled();
      expect(closedWith).toEqual([edited]);
    });
  });
});
