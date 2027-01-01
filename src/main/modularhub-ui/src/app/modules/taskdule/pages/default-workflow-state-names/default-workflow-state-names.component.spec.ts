import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { AutoFocus } from 'primeng/autofocus';
import { InputText } from 'primeng/inputtext';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { DefaultWorkflowStateNamesComponent } from 'app/modules/taskdule/pages/default-workflow-state-names/default-workflow-state-names.component';

describe('DefaultWorkflowStateNamesComponent', () => {
  let fixture: ComponentFixture<DefaultWorkflowStateNamesComponent>;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    TestBed.inject(TranslateService).use('it');
    fixture = TestBed.createComponent(DefaultWorkflowStateNamesComponent);
    fixture.componentRef.setInput('names', { en: 'Done', it: 'Fatto' });
    await fixture.whenStable();
  });

  function inputs(): NgModel[] {
    return fixture.debugElement
      .queryAll(By.directive(InputText))
      .map((debug) => debug.injector.get(NgModel));
  }

  it('should show the current language first', () => {
    expect(inputs().map((model) => model.model)).toEqual(['Fatto', 'Done']);
  });

  it('should change only the name of the edited language', () => {
    inputs()[1].viewToModelUpdate('Completed');

    expect(fixture.componentInstance.names()).toEqual({ en: 'Completed', it: 'Fatto' });
  });

  it('should not allow to edit the names when read only', async () => {
    fixture.componentRef.setInput('readonly', true);
    await fixture.whenStable();

    expect(inputs()).toEqual([]);
  });

  it('should ask to edit the names and focus the clicked one', async () => {
    let asked = 0;
    fixture.componentInstance.edit.subscribe(() => asked++);
    fixture.componentRef.setInput('readonly', true);
    await fixture.whenStable();

    fixture.debugElement
      .queryAll(By.directive(ClickToEditDirective))[1]
      .injector.get(ClickToEditDirective)
      .appClickToEdit.emit();
    fixture.componentRef.setInput('readonly', false);
    await fixture.whenStable();

    expect(asked).toBe(1);
    expect(
      fixture.debugElement
        .queryAll(By.directive(AutoFocus))
        .map((debug) => debug.injector.get(AutoFocus).autofocus),
    ).toEqual([false, true]);
  });
});
