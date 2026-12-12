import { formSnapshot } from 'app/core/utils/functions/form.utils';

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
