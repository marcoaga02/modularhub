export type UserAction = { kind: 'reset-password' } | { kind: 'delete'; disabled: boolean };

export interface UserActionRules {
  canUpdate: boolean;
  canResetPassword: boolean;
  canDelete: boolean;
  isOwnAccount: boolean;
}

export function menuActions(rules: UserActionRules): UserAction[] {
  const actions: UserAction[] = [];
  if (rules.canResetPassword) {
    actions.push({ kind: 'reset-password' });
  }
  if (rules.canDelete) {
    actions.push({ kind: 'delete', disabled: rules.isOwnAccount });
  }
  return actions;
}

export function hasActions(rules: UserActionRules): boolean {
  return rules.canUpdate || menuActions(rules).length > 0;
}
