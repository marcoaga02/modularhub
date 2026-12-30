import { upsertById } from 'app/core/utils/functions/collection.utils';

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
