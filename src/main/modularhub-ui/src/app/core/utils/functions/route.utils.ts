/** First segment of the URL path, ignoring query and fragment; empty for the root. */
export function topLevelPath(url: string): string {
  return url.split(/[/?#]/)[1] ?? '';
}
