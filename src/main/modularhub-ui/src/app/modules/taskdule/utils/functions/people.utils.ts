import { Account } from 'app/core/api/generated';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName } from 'app/core/utils/functions/person-name.utils';

interface Person {
  firstname: string;
  lastname: string;
  username: string;
}

/** Texts a person can be found by, one per line: the name, in either order, and the username. */
export function getSearchText({ firstname, lastname, username }: Person): string {
  return [getFullName(firstname, lastname), getFullName(lastname, firstname), username].join('\n');
}

/** People whose search text contains the text, ignoring the case. */
export function filterPeople<T extends Person>(people: T[], text: string): T[] {
  const searched = text.trim().toLowerCase();

  return people.filter((person) => getSearchText(person).toLowerCase().includes(searched));
}

/** People with the current user, when present, before the others, which keep their order. */
export function currentUserFirst<T extends Person>(people: T[], account: Account | null): T[] {
  const isCurrentUser = ({ username }: T) => isCurrentAccount(username, account);

  return [...people.filter(isCurrentUser), ...people.filter((person) => !isCurrentUser(person))];
}
