import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { WorkflowStateRequest, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { WorkflowStateCreateComponent } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.component';

describe('WorkflowStateCreateComponent', () => {
  const doing: WorkflowStateResponse = {
    id: 'doing-id' as UUID,
    name: 'Doing',
    initialState: false,
    finalState: false,
  };

  let fixture: ComponentFixture<WorkflowStateCreateComponent>;
  let confirmDialog: { confirmDiscardChanges: Mock };
  let created: WorkflowStateRequest[];
  let cancelled: number;

  beforeEach(async () => {
    confirmDialog = { confirmDiscardChanges: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ConfirmDialogService, useValue: confirmDialog },
      ],
    });
    fixture = TestBed.createComponent(WorkflowStateCreateComponent);
    fixture.componentRef.setInput('states', [doing]);
    created = [];
    cancelled = 0;
    fixture.componentInstance.create.subscribe((request) => created.push(request));
    fixture.componentInstance.cancelled.subscribe(() => cancelled++);
    await fixture.whenStable();
  });

  function nameInput() {
    return fixture.debugElement.query(By.directive(InputText));
  }

  async function typeName(name: string) {
    nameInput().injector.get(NgModel).viewToModelUpdate(name);
    await fixture.whenStable();
  }

  async function toggle(index: number, checked: boolean) {
    fixture.debugElement
      .queryAll(By.directive(ToggleSwitch))
      [index].injector.get(NgModel)
      .viewToModelUpdate(checked);
    await fixture.whenStable();
  }

  function buttons(): Button[] {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((button) => button.componentInstance);
  }

  function clickCancel() {
    buttons()[0].onClick.emit(new MouseEvent('click'));
  }

  function clickCreate() {
    buttons()[1].onClick.emit(new MouseEvent('click'));
  }

  describe('create', () => {
    it('should create the state with the trimmed name and the chosen type', async () => {
      await typeName(' Review ');
      await toggle(1, true);

      clickCreate();

      expect(created).toEqual([{ name: 'Review', initialState: false, finalState: true }]);
    });

    it('should create the state on enter', async () => {
      await typeName('Review');

      nameInput().triggerEventHandler('keydown.enter');

      expect(created).toEqual([{ name: 'Review', initialState: false, finalState: false }]);
    });

    it('should not create a state without a name', async () => {
      await typeName('  ');

      clickCreate();

      expect(created).toEqual([]);
    });

    it('should not create a state with the name of another one', async () => {
      await typeName('doing');

      clickCreate();

      expect(created).toEqual([]);
    });

    it('should not create a state both initial and final', async () => {
      await typeName('Review');
      await toggle(0, true);
      await toggle(1, true);

      clickCreate();
      await toggle(0, true);
      clickCreate();

      expect(created).toEqual([
        { name: 'Review', initialState: false, finalState: true },
        { name: 'Review', initialState: true, finalState: false },
      ]);
    });
  });

  describe('cancel', () => {
    it('should cancel right away when nothing was filled', () => {
      clickCancel();

      expect(cancelled).toBe(1);
      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
    });

    it('should cancel only when discarding the filled state is confirmed', async () => {
      await typeName('Review');

      clickCancel();
      expect(cancelled).toBe(0);
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();

      expect(cancelled).toBe(1);
    });
  });

  describe('hasChanges', () => {
    it('should have no changes until something is filled', async () => {
      expect(fixture.componentInstance.hasChanges()).toBe(false);

      await toggle(0, true);

      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });
  });
});
