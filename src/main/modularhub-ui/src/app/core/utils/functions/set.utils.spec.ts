import { withValue } from 'app/core/utils/functions/set.utils';

describe('withValue', () => {
  it('should add the value when it must be present', () => {
    expect(withValue(new Set(['a']), 'b', true)).toEqual(new Set(['a', 'b']));
  });

  it('should remove the value when it must not be present', () => {
    expect(withValue(new Set(['a', 'b']), 'a', false)).toEqual(new Set(['b']));
  });

  it('should leave the set unchanged when the value is already as requested', () => {
    expect(withValue(new Set(['a']), 'a', true)).toEqual(new Set(['a']));
    expect(withValue(new Set(['a']), 'b', false)).toEqual(new Set(['a']));
  });

  it('should not modify the given set', () => {
    const set = new Set(['a']);

    withValue(set, 'b', true);

    expect(set).toEqual(new Set(['a']));
  });
});
