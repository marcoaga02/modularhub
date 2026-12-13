import { Account } from 'app/core/api/generated';

export function isCurrentAccount(username: string, account: Account | null): boolean {
  return account?.username === username;
}
