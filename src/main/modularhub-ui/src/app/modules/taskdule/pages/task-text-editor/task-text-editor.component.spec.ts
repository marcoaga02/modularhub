import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgForm, NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { TaskTextEditorComponent } from 'app/modules/taskdule/pages/task-text-editor/task-text-editor.component';

describe('TaskTextEditorComponent', () => {
  let fixture: ComponentFixture<TaskTextEditorComponent>;
  let saved: string[];

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(TaskTextEditorComponent);
    fixture.componentRef.setInput('value', 'Cookie banner');
    fixture.componentRef.setInput('label', 'Name');
    fixture.componentRef.setInput('maxLength', 255);
    fixture.componentRef.setInput('saving', false);
    saved = [];
    fixture.componentInstance.save.subscribe((text) => saved.push(text));
    await fixture.whenStable();
  });

  function type(text: string) {
    fixture.debugElement.query(By.directive(NgModel)).injector.get(NgModel).viewToModelUpdate(text);
  }

  function submit() {
    fixture.debugElement
      .query(By.directive(NgForm))
      .injector.get(NgForm)
      .onSubmit(new Event('submit'));
  }

  it('should save the trimmed text', () => {
    type(' Cookie policy ');

    submit();

    expect(saved).toEqual(['Cookie policy']);
  });

  it('should not save when only the outer spaces change', () => {
    type(' Cookie banner ');

    submit();

    expect(fixture.componentInstance.hasChanges()).toBe(false);
    expect(saved).toEqual([]);
  });

  it('should not save a blank text when it is required', () => {
    fixture.componentRef.setInput('required', true);
    type('  ');

    submit();

    expect(fixture.componentInstance.hasChanges()).toBe(true);
    expect(saved).toEqual([]);
  });

  it('should save a blank text as empty when it is not required', () => {
    type('  ');

    submit();

    expect(saved).toEqual(['']);
  });

  it('should not save again while saving', () => {
    type('Cookie policy');
    fixture.componentRef.setInput('saving', true);

    submit();

    expect(saved).toEqual([]);
  });

  it('should keep the typed text when the value is reloaded', () => {
    type('Cookie policy');
    fixture.componentRef.setInput('value', 'Banner');

    submit();

    expect(saved).toEqual(['Cookie policy']);
  });
});
