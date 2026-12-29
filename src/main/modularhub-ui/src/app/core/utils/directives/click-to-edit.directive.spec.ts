import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';

@Component({
  imports: [ClickToEditDirective],
  template: `<p (appClickToEdit)="edits.set(edits() + 1)">Cookie banner</p>`,
})
class HostComponent {
  readonly edits = signal(0);
}

describe('ClickToEditDirective', () => {
  let fixture: ComponentFixture<HostComponent>;
  let element: HTMLElement;

  beforeEach(() => {
    fixture = TestBed.createComponent(HostComponent);
    element = fixture.debugElement.query(By.directive(ClickToEditDirective)).nativeElement;
  });

  afterEach(() => document.getSelection()!.removeAllRanges());

  it('should edit on click', () => {
    element.click();

    expect(fixture.componentInstance.edits()).toBe(1);
  });

  it('should not edit when the click ends a text selection', () => {
    document.body.append(fixture.nativeElement);
    document.getSelection()!.selectAllChildren(element);

    element.click();

    expect(fixture.componentInstance.edits()).toBe(0);
  });

  it('should edit with enter without typing it in the field that opens', () => {
    const enter = new KeyboardEvent('keydown', { key: 'Enter', cancelable: true });

    element.dispatchEvent(enter);

    expect(fixture.componentInstance.edits()).toBe(1);
    expect(enter.defaultPrevented).toBe(true);
  });
});
