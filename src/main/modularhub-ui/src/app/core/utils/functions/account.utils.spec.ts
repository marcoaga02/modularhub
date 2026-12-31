import { Account, Language } from 'app/core/api/generated';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';

describe('isCurrentAccount', () => {
  const account: Account = {
    identityId: 'identity-id',
    email: 'mario@test.it',
    username: 'mario',
    firstName: 'Mario',
    lastName: 'Rossi',
    admin: false,
    permissions: [],
    preferences: { language: Language.It },
  };

  it('should be true for the username of the account', () => {
    expect(isCurrentAccount('mario', account)).toBe(true);
  });

  it('should be false for another username', () => {
    expect(isCurrentAccount('luigi', account)).toBe(false);
  });

  it('should be false when the account is not loaded', () => {
    expect(isCurrentAccount('mario', null)).toBe(false);
  });
});
