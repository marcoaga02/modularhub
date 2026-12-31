import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import {
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { DefaultWorkflowStateCreateComponent } from 'app/modules/taskdule/pages/default-workflow-state-create/default-workflow-state-create.component';
import { DefaultWorkflowStateNamesComponent } from 'app/modules/taskdule/pages/default-workflow-state-names/default-workflow-state-names.component';
import { WorkflowStateCreateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-create-switches/workflow-state-create-switches.component';

describe('DefaultWorkflowStateCreateComponent', () => {
  const doing: DefaultWorkflowStateResponse = {
    id: 'doing-id' as UUID,
    translations: [
      { language: Language.En, name: 'Doing' },
      { language: Language.It, name: 'In corso' },
    ],
    initialState: false,
    finalState: false,
  };

  let fixture: ComponentFixture<DefaultWorkflowStateCreateComponent>;
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let created: DefaultWorkflowStateRequest[];
  let cancelled: number;

  beforeEach(async () => {
    confirmDialog = mockConfirmDialog();
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ConfirmDialogService, useValue: confirmDialog },
      ],
    });
    fixture = TestBed.createComponent(DefaultWorkflowStateCreateComponent);
    fixture.componentRef.setInput('states', [doing]);
    created = [];
    cancelled = 0;
    fixture.componentInstance.create.subscribe((request) => created.push(request));
    fixture.componentInstance.cancelled.subscribe(() => cancelled++);
    await fixture.whenStable();
  });

  function namesPanel(): DefaultWorkflowStateNamesComponent {
    return fixture.debugElement.query(By.directive(DefaultWorkflowStateNamesComponent))
      .componentInstance;
  }

  async function typeNames(en: string, it: string) {
    namesPanel().names.set({ en, it });
    await fixture.whenStable();
  }

  function switches(): WorkflowStateCreateSwitchesComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateCreateSwitchesComponent))
      .componentInstance;
  }

  function buttons(): Button[] {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((button) => button.componentInstance);
  }

  function clickCancel() {
    buttons()[0].onClick.emit(new MouseEvent('click'));
  }

  async function clickCreate() {
    buttons()[1].onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  describe('create', () => {
    it('should create the state with the trimmed names and the chosen type', async () => {
      await typeNames(' Review ', 'Revisione');
      switches().finalState.set(true);

      await clickCreate();

      expect(created).toEqual([
        {
          translations: [
            { language: Language.En, name: 'Review' },
            { language: Language.It, name: 'Revisione' },
          ],
          initialState: false,
          finalState: true,
        },
      ]);
    });

    it('should not create a state without a name in every language and show what is missing', async () => {
      await typeNames('Review', ' ');

      await clickCreate();

      expect(created).toEqual([]);
      expect(namesPanel().errors()).toEqual({ it: 'name-required' });
    });

    it('should show a duplicate name before creating and not create the state', async () => {
      await typeNames('Review', 'in corso');
      expect(namesPanel().errors()).toEqual({ it: 'duplicate-name' });

      await clickCreate();

      expect(created).toEqual([]);
    });
  });

  describe('cancel', () => {
    it('should cancel right away when nothing was filled', () => {
      clickCancel();

      expect(cancelled).toBe(1);
      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
    });

    it('should cancel only when discarding the filled state is confirmed', async () => {
      await typeNames('Review', '');

      clickCancel();
      expect(cancelled).toBe(0);
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();

      expect(cancelled).toBe(1);
    });
  });

  describe('hasChanges', () => {
    it('should have no changes until something is filled', async () => {
      expect(fixture.componentInstance.hasChanges()).toBe(false);

      switches().initialState.set(true);

      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });
  });
});
