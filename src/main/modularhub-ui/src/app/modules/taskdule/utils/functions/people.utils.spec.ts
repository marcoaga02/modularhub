import { Account } from 'app/core/api/generated';
import {
  currentUserFirst,
  filterPeople,
  getSearchText,
} from 'app/modules/taskdule/utils/functions/people.utils';

describe('people.utils', () => {
  const mario = { firstname: 'Mario', lastname: 'Rossi', username: 'supermario' };
  const luisa = { firstname: 'Luisa', lastname: 'Bianchi', username: 'l.bianchi' };
  const carla = { firstname: 'Carla', lastname: 'Verdi', username: 'carla' };
  const people = [mario, luisa, carla];

  describe('getSearchText', () => {
    it('should contain the name in both orders and the username', () => {
      expect(getSearchText(mario)).toBe('Mario Rossi\nRossi Mario\nsupermario');
    });
  });

  describe('filterPeople', () => {
    it('should keep everyone without a text', () => {
      expect(filterPeople(people, '  ')).toEqual(people);
    });

    it.each(['mario r', 'rossi mario', 'SUPER', ' rossi '])(
      'should find a person by name in either order or username: "%s"',
      (text) => {
        expect(filterPeople(people, text)).toEqual([mario]);
      },
    );

    it('should find nobody when nothing matches', () => {
      expect(filterPeople(people, 'giulia')).toEqual([]);
    });
  });

  describe('currentUserFirst', () => {
    it('should move the current user to the top and keep the order of the others', () => {
      const account = { username: 'carla' } as Account;

      expect(currentUserFirst(people, account)).toEqual([carla, mario, luisa]);
    });

    it('should keep the order when the current user is not among the people', () => {
      const account = { username: 'admin' } as Account;

      expect(currentUserFirst(people, account)).toEqual(people);
    });

    it('should keep the order when the account is not loaded', () => {
      expect(currentUserFirst(people, null)).toEqual(people);
    });
  });
});
