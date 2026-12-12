/** Copy of the set with the value added or removed. */
export function withValue<T>(set: ReadonlySet<T>, value: T, present: boolean): ReadonlySet<T> {
  const updated = new Set(set);
  if (present) {
    updated.add(value);
  } else {
    updated.delete(value);
  }
  return updated;
}
