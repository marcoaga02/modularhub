/**
 * Offset of the page to show after removing an item from the current one: the previous page when
 * the removed item was the only one shown, so that an empty page is never left on screen.
 */
export function offsetAfterRemoval(offset: number, limit: number, shownCount: number): number {
  return shownCount === 1 && offset > 0 ? Math.max(offset - limit, 0) : offset;
}
