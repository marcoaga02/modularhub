import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { WorkflowStateDeleteComponent } from 'app/modules/taskdule/pages/workflow-state-delete/workflow-state-delete.component';

describe('WorkflowStateDeleteComponent', () => {
  const DELETE = 'modules.taskdule.pages.workflow-state-delete.delete';
  const CANCEL = 'general.button.label.cancel';

  function stateWith(name: string, taskCount = 0): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState: false, finalState: false, taskCount };
  }

  const doing = stateWith('Doing', 2);
  const done = stateWith('Done');

  let fixture: ComponentFixture<WorkflowStateDeleteComponent>;
  let closedWith: unknown[];

  beforeEach(async () => {
    const ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));

    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        {
          provide: DynamicDialogConfig,
          useValue: {
            data: { state: doing, workflow: { states: [doing, done], transitions: [] } },
          },
        },
        { provide: DynamicDialogRef, useValue: ref },
      ],
    });
    fixture = TestBed.createComponent(WorkflowStateDeleteComponent);
    await fixture.whenStable();
  });

  async function selectTarget(id: UUID) {
    fixture.debugElement.query(By.directive(NgModel)).injector.get(NgModel).viewToModelUpdate(id);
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

  it('should allow to delete only once the target state is chosen', async () => {
    expect(button(DELETE).disabled).toBe(true);

    await selectTarget(done.id);

    expect(button(DELETE).disabled).toBe(false);
  });

  it('should close with the chosen target state', async () => {
    await selectTarget(done.id);

    await click(DELETE);

    expect(closedWith).toEqual([done.id]);
  });

  it('should close without a target state when cancelled', async () => {
    await selectTarget(done.id);

    await click(CANCEL);

    expect(closedWith).toEqual([undefined]);
  });
});
