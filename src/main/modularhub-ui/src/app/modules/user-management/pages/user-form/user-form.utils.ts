import { AbstractControl, ValidationErrors } from '@angular/forms';
import { Gender, Language } from 'app/core/api/generated';
import { UserResponse, UserUpdateRequest } from 'app/modules/user-management/api/generated';

export const USER_MAX_LENGTHS = {
  firstname: 255,
  lastname: 255,
  taxIdNumber: 16,
  mobileNumber: 20,
  email: 255,
  username: 255,
};

/** Italian tax ID; any digit can be replaced by a letter to tell apart people with the same code. */
export const TAX_ID_NUMBER_PATTERN =
  /^[A-Z]{6}[\dL-NP-V]{2}[A-Z][\dL-NP-V]{2}[A-Z][\dL-NP-V]{3}[A-Z]$/i;

export interface UserFormValue {
  firstname: string;
  lastname: string;
  gender: Gender | null;
  language: Language | null;
  mobileNumber: string;
  taxIdNumber: string;
  email: string;
  username: string;
  enabled: boolean;
}

/** Form validator that reports `passwordMismatch` when the password and its confirmation differ. */
export function passwordsMatch(form: AbstractControl): ValidationErrors | null {
  const { password, passwordConfirmation } = form.value;
  return password === passwordConfirmation ? null : { passwordMismatch: true };
}

/**
 * Form value for an existing user: missing optional fields become empty.
 */
export function toUserFormValue(user: UserResponse): UserFormValue {
  return {
    firstname: user.firstname,
    lastname: user.lastname,
    gender: user.gender ?? null,
    language: user.language ?? null,
    mobileNumber: user.mobileNumber ?? '',
    taxIdNumber: user.taxIdNumber ?? '',
    email: user.email,
    username: user.username,
    enabled: user.enabled,
  };
}

/**
 * Request body from a valid form; gender and language are required there, so they are never null.
 * An empty mobile number is left out, so it is cleared.
 */
export function toUserRequest(value: UserFormValue): UserUpdateRequest {
  return {
    firstname: value.firstname,
    lastname: value.lastname,
    gender: value.gender!,
    language: value.language!,
    mobileNumber: value.mobileNumber || undefined,
    taxIdNumber: value.taxIdNumber,
    email: value.email,
    username: value.username,
    enabled: value.enabled,
  };
}
