package com.marcoaga02.modularhub.core.util.constant;

import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.Map;

public final class SecurityConstants {

    private SecurityConstants() {
        /* This utility class should not be instantiated */
    }

    public static final String PERMISSION_PREFIX = "PERMISSION_";

    public static final String ADMIN_ROLE_CODE = "ADMIN";

    public static final Map<Language, RoleText> ADMIN_ROLE_TEXTS = Map.of(
            Language.IT, new RoleText("Amministratore", "Accesso completo a tutte le funzionalità"),
            Language.EN, new RoleText("Administrator", "Full access to every feature"));

}
