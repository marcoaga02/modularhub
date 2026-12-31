import { TestBed } from '@angular/core/testing';
import { FormControl, FormGroup } from '@angular/forms';
import {
  formSnapshot,
  requiredText,
  scrollToFirstInvalid,
  trackFormChanges,
} from 'app/core/utils/functions/form.utils';

describe('formSnapshot', () => {
  it('should be equal for values with the same fields', () => {
    expect(formSnapshot({ name: 'a', ids: ['x'] }, ['ids'])).toBe(
      formSnapshot({ name: 'a', ids: ['x'] }, ['ids']),
    );
  });

  it('should ignore the order of the unordered arrays', () => {
    expect(formSnapshot({ ids: ['x', 'y'] }, ['ids'])).toBe(
      formSnapshot({ ids: ['y', 'x'] }, ['ids']),
    );
  });

  it('should keep the order of the other arrays', () => {
    expect(formSnapshot({ ids: ['x', 'y'], tags: ['a', 'b'] }, ['ids'])).not.toBe(
      formSnapshot({ ids: ['x', 'y'], tags: ['b', 'a'] }, ['ids']),
    );
  });

  it('should differ when a field changes', () => {
    expect(formSnapshot({ name: 'a', ids: ['x'] }, ['ids'])).not.toBe(
      formSnapshot({ name: 'b', ids: ['x'] }, ['ids']),
    );
  });

  it('should differ when an unordered array has different values', () => {
    expect(formSnapshot({ ids: ['x', 'y'] }, ['ids'])).not.toBe(
      formSnapshot({ ids: ['x', 'z'] }, ['ids']),
    );
  });

  it('should differ when a nested field changes', () => {
    expect(formSnapshot({ translations: { en: { name: 'a' } }, ids: [] }, ['ids'])).not.toBe(
      formSnapshot({ translations: { en: { name: 'b' } }, ids: [] }, ['ids']),
    );
  });

  it('should not modify the given value', () => {
    const value = { ids: ['y', 'x'] };

    formSnapshot(value, ['ids']);

    expect(value.ids).toEqual(['y', 'x']);
  });
});

describe('scrollToFirstInvalid', () => {
  const scrollIntoView = vi.spyOn(Element.prototype, 'scrollIntoView');

  beforeEach(() => scrollIntoView.mockClear());

  function container(html: string): HTMLElement {
    const element = document.createElement('div');
    element.innerHTML = html;
    return element;
  }

  it('should scroll to the first invalid field, not to the groups that contain it', () => {
    const element = container(`
      <form class="ng-invalid">
        <input id="valid" class="ng-valid" />
        <div class="ng-invalid"><input id="first" class="ng-invalid" /></div>
        <input id="second" class="ng-invalid" />
      </form>
    `);

    scrollToFirstInvalid(element);

    expect(scrollIntoView.mock.contexts).toEqual([element.querySelector('#first')]);
  });

  it('should not scroll when every field is valid', () => {
    scrollToFirstInvalid(container('<form class="ng-valid"><input class="ng-valid" /></form>'));

    expect(scrollIntoView).not.toHaveBeenCalled();
  });
});

describe('requiredText', () => {
  it.each(['', ' ', ' \t\n'])('should report a missing text for %j', (text) => {
    expect(requiredText(new FormControl(text, { nonNullable: true }))).toEqual({ required: true });
  });

  it.each(['a', ' a '])('should accept %j', (text) => {
    expect(requiredText(new FormControl(text, { nonNullable: true }))).toBeNull();
  });
});

describe('trackFormChanges', () => {
  function setUp() {
    const form = new FormGroup({
      name: new FormControl('a', { nonNullable: true }),
      ids: new FormControl(['x', 'y'], { nonNullable: true }),
    });
    return { form, changes: TestBed.runInInjectionContext(() => trackFormChanges(form, ['ids'])) };
  }

  it('should report a change until the initial value is back', () => {
    const { form, changes } = setUp();
    expect(changes.hasChanges()).toBe(false);

    form.patchValue({ name: 'b' });
    expect(changes.hasChanges()).toBe(true);

    form.patchValue({ name: 'a' });
    expect(changes.hasChanges()).toBe(false);
  });

  it('should ignore the order of the unordered arrays', () => {
    const { form, changes } = setUp();

    form.patchValue({ ids: ['y', 'x'] });

    expect(changes.hasChanges()).toBe(false);
  });

  it('should compare with the current value after a reset', () => {
    const { form, changes } = setUp();
    form.patchValue({ name: 'b' });

    changes.reset();
    expect(changes.hasChanges()).toBe(false);

    form.patchValue({ name: 'a' });
    expect(changes.hasChanges()).toBe(true);
  });
});
