import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgForm, NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { TextEditorComponent } from 'app/modules/taskdule/pages/text-editor/text-editor.component';

describe('TextEditorComponent', () => {
  let fixture: ComponentFixture<TextEditorComponent>;
  let saved: string[];

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(TextEditorComponent);
    fixture.componentRef.setInput('value', 'Cookie banner');
    fixture.componentRef.setInput('label', 'Name');
    fixture.componentRef.setInput('maxLength', 255);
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

  it('should not save a text refused by the validation', () => {
    fixture.componentRef.setInput('validate', (text: string) =>
      text === 'Taken' ? 'duplicate' : undefined,
    );
    type(' Taken ');
    submit();
    expect(saved).toEqual([]);

    type('Free');
    submit();
    expect(saved).toEqual(['Free']);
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
