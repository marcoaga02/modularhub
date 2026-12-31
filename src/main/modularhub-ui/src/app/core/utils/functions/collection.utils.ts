/** Replaces the item with the same id, or appends it when it is new. */
export function upsertById<T extends { id: string }>(items: T[], saved: T): T[] {
  return items.some((item) => item.id === saved.id)
    ? items.map((item) => (item.id === saved.id ? saved : item))
    : [...items, saved];
}

export function range(length: number): number[] {
  return Array.from({ length }, (_, index) => index);
}
