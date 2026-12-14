/** Whether the typed text confirms the project name: exact match, surrounding spaces ignored. */
export function matchesProjectName(typed: string, name: string): boolean {
  return typed.trim() === name;
}
