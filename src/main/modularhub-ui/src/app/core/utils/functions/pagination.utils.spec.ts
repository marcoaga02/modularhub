import { offsetAfterRemoval } from 'app/core/utils/functions/pagination.utils';

describe('offsetAfterRemoval', () => {
  it('should go back to the previous page when the only item shown is removed', () => {
    expect(offsetAfterRemoval(24, 12, 1)).toBe(12);
  });

  it('should stay on the page when other items are left', () => {
    expect(offsetAfterRemoval(24, 12, 2)).toBe(24);
  });

  it('should stay on the first page', () => {
    expect(offsetAfterRemoval(0, 12, 1)).toBe(0);
  });

  it('should not go before the first page', () => {
    expect(offsetAfterRemoval(5, 12, 1)).toBe(0);
  });
});
