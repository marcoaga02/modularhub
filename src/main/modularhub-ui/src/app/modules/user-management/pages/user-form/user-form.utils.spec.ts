import { FormControl, FormGroup } from '@angular/forms';
import { Gender, Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { UserResponse } from 'app/modules/user-management/api/generated';
import {
  TAX_ID_NUMBER_PATTERN,
  passwordsMatch,
  toUserFormValue,
  toUserRequest,
  UserFormValue,
} from 'app/modules/user-management/pages/user-form/user-form.utils';

describe('user form utils', () => {
  const user: UserResponse = {
    id: 'user-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    gender: Gender.M,
    language: Language.It,
    mobileNumber: '3331234567',
    taxIdNumber: 'RSSMRA80A01H501U',
    email: 'mario@test.it',
    username: 'mario.rossi',
    enabled: true,
    roles: [],
  };

  const formValue: UserFormValue = {
    firstname: 'Mario',
    lastname: 'Rossi',
    gender: Gender.M,
    language: Language.It,
    mobileNumber: '3331234567',
    taxIdNumber: 'RSSMRA80A01H501U',
    email: 'mario@test.it',
    username: 'mario.rossi',
    enabled: true,
  };

  describe('TAX_ID_NUMBER_PATTERN', () => {
    it.each(['RSSMRA80A01H501U', 'rssmra80a01h501u', 'RSSMRA80A01H50MU', 'RSSMRALMANPQRSTU'])(
      'should accept %s',
      (taxIdNumber) => {
        expect(taxIdNumber).toMatch(TAX_ID_NUMBER_PATTERN);
      },
    );

    it.each(['RSSMRA80A01H501', 'RSSMRA80A01H501UX', 'RSSMRA80A01H50AU', 'RSSMRA80A01H50OU', ''])(
      'should reject "%s"',
      (taxIdNumber) => {
        expect(taxIdNumber).not.toMatch(TAX_ID_NUMBER_PATTERN);
      },
    );
  });

  describe('passwordsMatch', () => {
    function passwords(password: string, confirmation: string) {
      return new FormGroup({
        username: new FormControl('mario.rossi'),
        password: new FormControl(password),
        passwordConfirmation: new FormControl(confirmation),
      });
    }

    it('should accept equal passwords', () => {
      expect(passwordsMatch(passwords('Secret123!', 'Secret123!'))).toBeNull();
    });

    it('should reject different passwords', () => {
      expect(passwordsMatch(passwords('Secret123!', 'Other123!'))).toEqual({
        passwordMismatch: true,
      });
    });

    it('should reject passwords that differ only in case', () => {
      expect(passwordsMatch(passwords('Secret123!', 'secret123!'))).toEqual({
        passwordMismatch: true,
      });
    });

    it('should accept the form when both password fields are disabled', () => {
      const form = passwords('', 'ignored');
      form.controls.password.disable();
      form.controls.passwordConfirmation.disable();

      expect(passwordsMatch(form)).toBeNull();
    });
  });

  describe('toUserFormValue', () => {
    it('should map the user to the form value', () => {
      expect(toUserFormValue(user)).toEqual(formValue);
    });

    it('should leave empty the optional fields missing from the user', () => {
      const value = toUserFormValue({
        ...user,
        gender: undefined,
        language: undefined,
        mobileNumber: undefined,
        taxIdNumber: undefined,
      });

      expect(value.gender).toBeNull();
      expect(value.language).toBeNull();
      expect(value.mobileNumber).toBe('');
      expect(value.taxIdNumber).toBe('');
    });
  });

  describe('toUserRequest', () => {
    it('should map the form value to the request', () => {
      expect(toUserRequest(formValue)).toEqual({
        firstname: 'Mario',
        lastname: 'Rossi',
        gender: Gender.M,
        language: Language.It,
        mobileNumber: '3331234567',
        taxIdNumber: 'RSSMRA80A01H501U',
        email: 'mario@test.it',
        username: 'mario.rossi',
        enabled: true,
      });
    });

    it('should leave out an empty mobile number', () => {
      expect(toUserRequest({ ...formValue, mobileNumber: '' }).mobileNumber).toBeUndefined();
    });

    it('should not send the password fields of the form', () => {
      const withPasswords = { ...formValue, password: 'Secret123!', passwordConfirmation: 'x' };

      expect(toUserRequest(withPasswords)).not.toHaveProperty('password');
      expect(toUserRequest(withPasswords)).not.toHaveProperty('passwordConfirmation');
    });
  });
});
