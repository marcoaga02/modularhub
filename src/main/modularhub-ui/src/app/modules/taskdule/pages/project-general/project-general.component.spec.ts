import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { BehaviorSubject, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { ProjectGeneralComponent } from 'app/modules/taskdule/pages/project-general/project-general.component';
import { TextEditorComponent } from 'app/modules/taskdule/pages/text-editor/text-editor.component';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
  MEMBER_ROLE,
  SYSTEM_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectGeneralComponent', () => {
  const NAME = 0;
  const DESCRIPTION = 1;
  const DELETE = 'general.button.label.delete';
  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    description: 'Modular application',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };

  let fixture: ComponentFixture<ProjectGeneralComponent>;
  let route: { data: BehaviorSubject<{ project: ProjectResponse }> };
  let router: { navigate: Mock; navigateByUrl: Mock };
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let deleted: Subject<ProjectResponse>;
  let projectDialogs: { delete: Mock };
  let projectService: { updateProject: Mock };

  beforeEach(async () => {
    route = { data: new BehaviorSubject({ project }) };
    router = { navigate: vi.fn(), navigateByUrl: vi.fn() };
    confirmDialog = mockConfirmDialog();
    deleted = new Subject();
    projectDialogs = { delete: vi.fn().mockReturnValue(deleted) };
    projectService = { updateProject: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ActivatedRoute, useValue: route },
        { provide: Router, useValue: router },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: ProjectDialogsService, useValue: projectDialogs },
        { provide: ProjectService, useValue: projectService },
        {
          provide: WorkflowService,
          useValue: { getWorkflow: () => of({ states: [], transitions: [] }) },
        },
        { provide: ProjectMemberService, useValue: { getMembers: () => of([]) } },
      ],
    });
    fixture = TestBed.createComponent(ProjectGeneralComponent);
    await fixture.whenStable();
  });

  async function open(field: number) {
    const triggers = fixture.debugElement.queryAll(By.directive(ClickToEditDirective));
    triggers[field].injector.get(ClickToEditDirective).appClickToEdit.emit();
    await fixture.whenStable();
  }

  function editor(): TextEditorComponent | undefined {
    return fixture.debugElement.query(By.directive(TextEditorComponent))?.componentInstance;
  }

  async function save(text: string) {
    editor()!.save.emit(text);
    await fixture.whenStable();
  }

  function markAsChanged() {
    vi.spyOn(editor()!, 'hasChanges').mockReturnValue(true);
  }

  function deleteButton(): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find(({ label }) => label === DELETE);
  }

  describe('texts', () => {
    it('should save the name keeping the description and reload the project of the route', async () => {
      projectService.updateProject.mockReturnValue(of({ ...project, name: 'Hub' }));
      await open(NAME);

      await save('Hub');

      expect(projectService.updateProject).toHaveBeenCalledWith(project.id, {
        name: 'Hub',
        description: project.description,
      });
      expect(editor()).toBeUndefined();
      expect(router.navigate).toHaveBeenCalledWith([], {
        relativeTo: route,
        onSameUrlNavigation: 'reload',
      });
    });

    it('should save the description keeping the last saved name', async () => {
      projectService.updateProject.mockReturnValue(of({ ...project, name: 'Hub' }));
      await open(NAME);
      await save('Hub');
      await open(DESCRIPTION);

      await save('Plugins');

      expect(projectService.updateProject).toHaveBeenLastCalledWith(project.id, {
        name: 'Hub',
        description: 'Plugins',
      });
    });

    it('should leave out an empty description', async () => {
      projectService.updateProject.mockReturnValue(of({ ...project, description: undefined }));
      await open(DESCRIPTION);

      await save('');

      expect(projectService.updateProject).toHaveBeenCalledWith(project.id, {
        name: project.name,
        description: undefined,
      });
    });

    it('should keep the editor open when the text cannot be saved', async () => {
      projectService.updateProject.mockReturnValue(throwError(() => new Error('conflict')));
      await open(NAME);
      const opened = editor();

      await save('Hub');

      expect(editor()).toBe(opened);
      expect(editor()!.saving()).toBe(false);
      expect(router.navigate).not.toHaveBeenCalled();
    });

    it('should not open the other text while saving', async () => {
      projectService.updateProject.mockReturnValue(new Subject());
      await open(NAME);
      await save('Hub');

      await open(0);

      expect(editor()!.value()).toBe(project.name);
    });

    it('should open the other text only once the changes are discarded', async () => {
      await open(NAME);
      markAsChanged();

      await open(0);
      expect(editor()!.value()).toBe(project.name);

      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();
      expect(editor()!.value()).toBe(project.description);
    });

    it('should have unsaved changes only while the open text is changed', async () => {
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await open(NAME);
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      markAsChanged();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });
  });

  describe('deletion', () => {
    it.each([MEMBER_ROLE, SYSTEM_ROLE])(
      'should offer the deletion only to the admin role',
      async (role) => {
        route.data.next({ project: { ...project, role } });
        await fixture.whenStable();

        expect(deleteButton()).toBeUndefined();
      },
    );

    it('should go to the project list only once the project is deleted', () => {
      deleteButton()!.onClick.emit(new MouseEvent('click'));
      expect(projectDialogs.delete).toHaveBeenCalledWith(project);
      expect(router.navigateByUrl).not.toHaveBeenCalled();

      deleted.next(project);

      expect(router.navigateByUrl).toHaveBeenCalledWith('/taskdule');
    });

    it('should leave the deleted project without asking for the unsaved changes', async () => {
      await open(NAME);
      markAsChanged();

      deleteButton()!.onClick.emit(new MouseEvent('click'));
      deleted.next(project);

      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);
    });
  });
});
