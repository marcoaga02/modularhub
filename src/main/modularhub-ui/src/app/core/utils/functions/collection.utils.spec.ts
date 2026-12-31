import { range, upsertById } from 'app/core/utils/functions/collection.utils';

describe('upsertById', () => {
  const first = { id: 'first', name: 'First' };
  const second = { id: 'second', name: 'Second' };
  const third = { id: 'third', name: 'Third' };

  it('should replace the item with the same id keeping its position', () => {
    const renamed = { ...second, name: 'Renamed' };

    expect(upsertById([first, second, third], renamed)).toEqual([first, renamed, third]);
  });

  it('should append the item when no item has its id', () => {
    expect(upsertById([first], second)).toEqual([first, second]);
  });

  it('should not modify the given items', () => {
    const items = [first];

    upsertById(items, second);

    expect(items).toEqual([first]);
  });
});

describe('range', () => {
  it('should return the numbers from zero up to the length', () => {
    expect(range(3)).toEqual([0, 1, 2]);
  });

  it('should return no numbers when the length is zero', () => {
    expect(range(0)).toEqual([]);
  });
});
