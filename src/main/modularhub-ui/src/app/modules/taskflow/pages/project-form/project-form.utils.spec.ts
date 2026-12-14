import { FormControl } from '@angular/forms';
import {
  projectCodeValidator,
  suggestProjectCode,
  toProjectCode,
  toProjectCreateRequest,
  toProjectUpdateRequest,
} from 'app/modules/taskflow/pages/project-form/project-form.utils';

describe('toProjectCode', () => {
  it('should turn the text to upper case', () => {
    expect(toProjectCode('web_2')).toBe('WEB_2');
  });

  it('should remove the spaces', () => {
    expect(toProjectCode(' M H ')).toBe('MH');
  });
});

describe('suggestProjectCode', () => {
  it('should use the initials of the words', () => {
    expect(suggestProjectCode('Sito personale')).toBe('SP');
  });

  it('should use the first three characters of a single word', () => {
    expect(suggestProjectCode('Homelab')).toBe('HOM');
  });

  it('should keep the whole single word when it is shorter', () => {
    expect(suggestProjectCode('Hi')).toBe('HI');
  });

  it('should ignore accents, symbols and extra spaces', () => {
    expect(suggestProjectCode('  Città -- nuova!  ')).toBe('CN');
  });

  it('should drop the leading digits', () => {
    expect(suggestProjectCode('2025 tesi magistrale')).toBe('TM');
  });

  it('should keep at most ten initials', () => {
    expect(suggestProjectCode('a b c d e f g h i j k l')).toBe('ABCDEFGHIJ');
  });

  it('should suggest nothing for a name without letters or digits', () => {
    expect(suggestProjectCode(' -- ')).toBe('');
  });
});

describe('toProjectCreateRequest', () => {
  it('should trim the name and the description', () => {
    expect(
      toProjectCreateRequest({ name: ' ModularHub ', code: 'MH', description: ' Platform ' }),
    ).toEqual({ name: 'ModularHub', code: 'MH', description: 'Platform' });
  });

  it('should leave out a blank description', () => {
    expect(toProjectCreateRequest({ name: 'ModularHub', code: 'MH', description: '  ' })).toEqual({
      name: 'ModularHub',
      code: 'MH',
      description: undefined,
    });
  });
});

describe('toProjectUpdateRequest', () => {
  it('should leave out the code and trim the name and the description', () => {
    expect(
      toProjectUpdateRequest({ name: ' ModularHub ', code: 'MH', description: ' Platform ' }),
    ).toEqual({ name: 'ModularHub', description: 'Platform' });
  });

  it('should leave out a blank description, so that it is removed', () => {
    expect(toProjectUpdateRequest({ name: 'ModularHub', code: 'MH', description: '  ' })).toEqual({
      name: 'ModularHub',
      description: undefined,
    });
  });
});

describe('projectCodeValidator', () => {
  function errorOf(code: string) {
    return projectCodeValidator(new FormControl(code, { nonNullable: true }));
  }

  it('should accept letters, digits and underscores starting with a letter', () => {
    expect(errorOf('WEB_2')).toBeNull();
  });

  it('should leave an empty code to the required validator', () => {
    expect(errorOf('')).toBeNull();
  });

  it('should report a code shorter than two characters', () => {
    expect(errorOf('A')).toEqual({ projectCode: 'min-length' });
  });

  it('should report a code that does not start with a letter', () => {
    expect(errorOf('1AB')).toEqual({ projectCode: 'start' });
    expect(errorOf('_AB')).toEqual({ projectCode: 'start' });
  });

  it('should report characters other than letters, digits and underscores', () => {
    expect(errorOf('AB-1')).toEqual({ projectCode: 'characters' });
    expect(errorOf('BÀ')).toEqual({ projectCode: 'characters' });
  });

  it('should report the rules in order when more are broken', () => {
    expect(errorOf('1')).toEqual({ projectCode: 'min-length' });
    expect(errorOf('1-')).toEqual({ projectCode: 'start' });
  });
});
