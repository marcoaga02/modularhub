package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.core.domain.model.AccountPreferences;
import com.marcoaga02.modularhub.core.domain.model.Gender;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public final class UserFixtures {

    private UserFixtures() {
    }

    public static User user(String key, Language language) {
        AccountPreferences preferences = new AccountPreferences();
        preferences.setLanguage(language);

        User user = new User();
        user.setPreferences(preferences);
        user.setIdentityId("identity-" + key);
        user.setFirstname("firstname-" + key);
        user.setLastname("lastname-" + key);
        user.setGender(Gender.M);
        user.setMobileNumber("000-" + key);
        user.setTaxIdNumber("TAX-" + key);
        user.setEmail(key + "@test.com");
        user.setUsername("username-" + key);
        user.setEnabled(true);
        return user;
    }

    public static Role role(String name, String... permissions) {
        Role role = new Role();
        role.setTranslations(translations(name));
        role.setPermissions(new HashSet<>(Set.of(permissions)));
        return role;
    }

    public static Set<RoleTranslation> translations(String name) {
        return Arrays.stream(Language.values())
                .map(language -> new RoleTranslation(language, name, "description-" + name))
                .collect(Collectors.toCollection(HashSet::new));
    }

    public static Role adminRole() {
        return systemRole(SecurityConstants.ADMIN_ROLE_CODE);
    }

    public static Role systemRole(String code) {
        Role role = new Role();
        role.setCode(code);
        role.setTranslations(translations("system-" + code));
        return role;
    }
}
