import { RoleResponse, RoleSummary, RoleTranslation } from 'app/core/api/generated';
import { DEFAULT_LANGUAGE } from 'app/core/utils/constants/languages';

export type TranslatedRole = Pick<RoleSummary, 'translations'>;

export type RoleItem = RoleResponse & { label: string };

/**
 * Translation in the given language, falling back to the default language and then to the first one
 * available.
 */
export function getRoleTranslation(
  role: TranslatedRole,
  language: string,
): RoleTranslation | undefined {
  return (
    role.translations.find((translation) => translation.language === language) ??
    role.translations.find((translation) => translation.language === DEFAULT_LANGUAGE) ??
    role.translations.at(0)
  );
}

/**
 * Role name with the same fallback as `getRoleTranslation`, empty when the role has no
 * translations.
 */
export function getRoleName(role: TranslatedRole, language: string): string {
  return getRoleTranslation(role, language)?.name ?? '';
}
