import { Account } from 'app/core/api/generated';
import { UserResponse } from 'app/modules/user-management/api/generated';

export type UserAction = { kind: 'reset-password' } | { kind: 'delete'; disabled: boolean };

export interface UserActionRules {
  canUpdate: boolean;
  canResetPassword: boolean;
  canDelete: boolean;
  isOwnAccount: boolean;
}

/** Whether the account can act on the user: only an admin can manage another admin. */
export function canManageUser(user: UserResponse, account: Account | null): boolean {
  return account?.admin || !user.roles.some((role) => role.admin);
}

/**
 * Actions of the overflow menu allowed by the permissions. Delete is kept but disabled on the own
 * account.
 */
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

/** Whether the user can act on the record at all, edit included. */
export function hasActions(rules: UserActionRules): boolean {
  return rules.canUpdate || menuActions(rules).length > 0;
}
