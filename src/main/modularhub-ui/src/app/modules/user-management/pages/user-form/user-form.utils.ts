import { AbstractControl, ValidationErrors } from '@angular/forms';
import { Gender, Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { UserResponse, UserUpdateRequest } from 'app/modules/user-management/api/generated';

export interface UserFormValue {
  firstname: string;
  lastname: string;
  gender: Gender | null;
  language: Language | null;
  mobileNumber: string;
  taxIdNumber: string;
  email: string;
  username: string;
  roleIds: UUID[];
  enabled: boolean;
}

export function passwordsMatch(form: AbstractControl): ValidationErrors | null {
  const { password, passwordConfirmation } = form.value;
  return password === passwordConfirmation ? null : { passwordMismatch: true };
}

export function toUserFormValue(user: UserResponse): UserFormValue {
  return {
    firstname: user.firstname,
    lastname: user.lastname,
    gender: user.gender,
    language: user.language ?? null,
    mobileNumber: user.mobileNumber ?? '',
    taxIdNumber: user.taxIdNumber,
    email: user.email,
    username: user.username,
    roleIds: user.roles.map((role) => role.id),
    enabled: user.enabled,
  };
}

export function toUserRequest(value: UserFormValue): UserUpdateRequest {
  return {
    firstname: value.firstname,
    lastname: value.lastname,
    gender: value.gender!,
    language: value.language!,
    mobileNumber: value.mobileNumber,
    taxIdNumber: value.taxIdNumber,
    email: value.email,
    username: value.username,
    roleIds: value.roleIds,
    enabled: value.enabled,
  };
}
