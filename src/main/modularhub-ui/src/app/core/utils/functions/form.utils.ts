type ArrayKeys<T> = { [K in keyof T]: T[K] extends readonly unknown[] ? K : never }[keyof T];

export function formSnapshot<T extends object>(value: T, unorderedArrays: ArrayKeys<T>[]): string {
  const unordered: readonly PropertyKey[] = unorderedArrays;
  return JSON.stringify(
    Object.fromEntries(
      Object.entries(value).map(([key, field]) => [
        key,
        unordered.includes(key) && Array.isArray(field) ? [...field].sort() : field,
      ]),
    ),
  );
}
