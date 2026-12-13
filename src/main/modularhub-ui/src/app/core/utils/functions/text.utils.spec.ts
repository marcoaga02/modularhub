import { getNameInitials } from 'app/core/utils/functions/text.utils';

describe('getNameInitials', () => {
  it('should return the first letter of the first two words in upper case', () => {
    expect(getNameInitials('project manager')).toBe('PM');
  });

  it('should ignore the words after the second', () => {
    expect(getNameInitials('Risorse umane interne')).toBe('RU');
  });

  it('should return a single letter when the name has one word', () => {
    expect(getNameInitials('Amministratore')).toBe('A');
  });

  it('should ignore leading, trailing and repeated spaces', () => {
    expect(getNameInitials('  Project   Manager ')).toBe('PM');
  });

  it('should return an empty string when the name is blank', () => {
    expect(getNameInitials('   ')).toBe('');
  });
});
