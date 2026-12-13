import {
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
