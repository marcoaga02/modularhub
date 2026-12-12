package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class SystemRoleInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    private final List<PermissionProvider> providers;

    public SystemRoleInitializer(RoleRepository roleRepository, List<PermissionProvider> providers) {
        this.roleRepository = roleRepository;
        this.providers = providers;
    }

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        createOrAlign(SecurityConstants.ADMIN_ROLE_CODE, CorePermissions.NAMESPACE, SecurityConstants.ADMIN_ROLE_TEXTS);
        providers.forEach(provider ->
                createOrAlign(provider.getNamespace(), provider.getNamespace(), provider.getSystemRoleTexts()));
    }

    private void createOrAlign(String code, String namespace, Map<Language, RoleText> texts) {
        Set<RoleTranslation> translations = toTranslations(texts);
        Optional<Role> existing = roleRepository.findByCode(code);

        if (existing.isEmpty()) {
            Role role = new Role();
            role.setCode(code);
            role.setNamespace(namespace);
            role.setTranslations(translations);
            roleRepository.save(role);
            log.info("System role {} initialized", code);
            return;
        }

        Role role = existing.get();
        if (!translations.equals(role.getTranslations())) {
            role.getTranslations().clear();
            role.getTranslations().addAll(translations);
            roleRepository.save(role);
            log.info("System role {} translations aligned", code);
        }
    }

    private static Set<RoleTranslation> toTranslations(Map<Language, RoleText> texts) {
        return texts.entrySet().stream()
                .map(entry -> new RoleTranslation(entry.getKey(), entry.getValue().name(), entry.getValue().description()))
                .collect(Collectors.toSet());
    }
}
