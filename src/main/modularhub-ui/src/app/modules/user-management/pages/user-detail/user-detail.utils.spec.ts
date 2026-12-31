import { Account, Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { UserResponse } from 'app/modules/user-management/api/generated';
import {
  canManageUser,
  hasActions,
  menuActions,
  UserActionRules,
} from 'app/modules/user-management/pages/user-detail/user-detail.utils';

describe('user-detail utils', () => {
  const nothing: UserActionRules = {
    canUpdate: false,
    canResetPassword: false,
    canDelete: false,
    isOwnAccount: false,
  };
  const everything: UserActionRules = {
    canUpdate: true,
    canResetPassword: true,
    canDelete: true,
    isOwnAccount: false,
  };

  describe('canManageUser', () => {
    const account: Account = {
      identityId: 'identity-id',
      email: 'editor@test.it',
      username: 'editor',
      firstName: 'User',
      lastName: 'Editor',
      admin: false,
      permissions: [],
      preferences: { language: Language.En },
    };
    const adminRole: RoleSummary = {
      id: 'admin-id' as UUID,
      namespace: 'CORE',
      admin: true,
      system: true,
      translations: [],
    };
    const customRole: RoleSummary = {
      ...adminRole,
      id: 'custom-id' as UUID,
      admin: false,
      system: false,
    };
    const userWith = (...roles: RoleSummary[]) => ({ roles }) as UserResponse;

    it('should allow anyone on a user without the admin role', () => {
      expect(canManageUser(userWith(customRole), account)).toBe(true);
      expect(canManageUser(userWith(), account)).toBe(true);
    });

    it('should not allow who is not admin on an admin', () => {
      expect(canManageUser(userWith(customRole, adminRole), account)).toBe(false);
    });

    it('should allow an admin on another admin', () => {
      expect(canManageUser(userWith(adminRole), { ...account, admin: true })).toBe(true);
    });

    it('should not allow anyone on an admin before the account is loaded', () => {
      expect(canManageUser(userWith(adminRole), null)).toBe(false);
    });
  });

  describe('menuActions', () => {
    it('should return the reset password action before the delete action when both are allowed', () => {
      expect(menuActions(everything)).toEqual([
        { kind: 'reset-password' },
        { kind: 'delete', disabled: false },
      ]);
    });

    it('should return only the reset password action with only the password reset permission', () => {
      expect(menuActions({ ...nothing, canResetPassword: true })).toEqual([
        { kind: 'reset-password' },
      ]);
    });

    it('should return only the delete action with only the delete permission', () => {
      expect(menuActions({ ...nothing, canDelete: true })).toEqual([
        { kind: 'delete', disabled: false },
      ]);
    });

    it('should disable the delete action on the account the user is signed in with', () => {
      expect(menuActions({ ...everything, isOwnAccount: true })).toContainEqual({
        kind: 'delete',
        disabled: true,
      });
    });

    it('should return no action without the reset password and delete permissions', () => {
      expect(menuActions({ ...nothing, canUpdate: true })).toEqual([]);
    });
  });

  describe('hasActions', () => {
    it('should be true with only the update permission', () => {
      expect(hasActions({ ...nothing, canUpdate: true })).toBe(true);
    });

    it('should be true with only a menu action', () => {
      expect(hasActions({ ...nothing, canDelete: true })).toBe(true);
    });

    it('should be false without any permission', () => {
      expect(hasActions(nothing)).toBe(false);
    });
  });
});
