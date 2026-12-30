import { TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { MessageService, ToastMessageOptions } from 'primeng/api';
import { DialogService } from 'primeng/dynamicdialog';
import { Observable, Subject } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectDeleteComponent } from 'app/modules/taskdule/pages/project-delete/project-delete.component';
import { ProjectFormComponent } from 'app/modules/taskdule/pages/project-form/project-form.component';
import { ProjectDialogsService } from 'app/modules/taskdule/utils/services/project-dialogs.service';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectDialogsService', () => {
  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };

  let service: ProjectDialogsService;
  let dialogClose: Subject<ProjectResponse | undefined>;
  let dialogService: {
    open: Mock<(component: unknown, config: { data: unknown }) => { onClose: Observable<unknown> }>;
  };
  let messages: ToastMessageOptions[];

  beforeEach(() => {
    dialogClose = new Subject();
    dialogService = { open: vi.fn(() => ({ onClose: dialogClose })) };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        MessageService,
        { provide: DialogService, useValue: dialogService },
      ],
    });

    messages = [];
    TestBed.inject(MessageService).messageObserver.subscribe((message) =>
      messages.push(...[message].flat()),
    );
    service = TestBed.inject(ProjectDialogsService);
  });

  describe.each([
    {
      action: 'create',
      open: () => service.create(),
      component: ProjectFormComponent,
      data: {},
      messageKey: 'creation-message',
    },
    {
      action: 'edit',
      open: () => service.edit(project),
      component: ProjectFormComponent,
      data: { project },
      messageKey: 'edit-message',
    },
    {
      action: 'delete',
      open: () => service.delete(project),
      component: ProjectDeleteComponent,
      data: { project },
      messageKey: 'delete-message',
    },
  ])('$action', ({ open, component, data, messageKey }) => {
    let emitted: ProjectResponse[];

    beforeEach(() => {
      emitted = [];
      open().subscribe((result) => emitted.push(result));
    });

    it('should open its dialog with its data', () => {
      const [openedComponent, config] = dialogService.open.mock.lastCall!;

      expect(openedComponent).toBe(component);
      expect(config.data).toEqual(data);
    });

    it('should show a message and emit the project when the dialog is confirmed', () => {
      dialogClose.next(project);

      expect(messages).toEqual([
        { severity: 'success', detail: `modules.taskdule.pages.project-list.${messageKey}` },
      ]);
      expect(emitted).toEqual([project]);
    });

    it('should do nothing when the dialog is cancelled', () => {
      dialogClose.next(undefined);

      expect(messages).toEqual([]);
      expect(emitted).toEqual([]);
    });
  });
});
