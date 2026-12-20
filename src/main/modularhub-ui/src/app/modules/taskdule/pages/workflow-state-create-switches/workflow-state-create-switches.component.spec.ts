import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { WorkflowStateCreateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-create-switches/workflow-state-create-switches.component';

describe('WorkflowStateCreateSwitchesComponent', () => {
  let fixture: ComponentFixture<WorkflowStateCreateSwitchesComponent>;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(WorkflowStateCreateSwitchesComponent);
    await fixture.whenStable();
  });

  function toggle(index: number, checked: boolean) {
    fixture.debugElement
      .queryAll(By.directive(ToggleSwitch))
      [index].injector.get(NgModel)
      .viewToModelUpdate(checked);
  }

  function flags() {
    const switches = fixture.componentInstance;
    return [switches.initialState(), switches.finalState()];
  }

  it('should turn off the final flag when the state is made initial', () => {
    toggle(1, true);

    toggle(0, true);

    expect(flags()).toEqual([true, false]);
  });

  it('should turn off the initial flag when the state is made final', () => {
    toggle(0, true);

    toggle(1, true);

    expect(flags()).toEqual([false, true]);
  });

  it('should turn a flag off without changing the other', () => {
    toggle(1, true);

    toggle(1, false);

    expect(flags()).toEqual([false, false]);
  });
});
