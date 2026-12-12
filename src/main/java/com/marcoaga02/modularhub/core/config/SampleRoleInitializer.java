package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.SampleRole;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@ConditionalOnProperty(name = "modularhub.sample-roles.enabled", havingValue = "true", matchIfMissing = true)
public class SampleRoleInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    private final List<PermissionProvider> providers;

    public SampleRoleInitializer(RoleRepository roleRepository, List<PermissionProvider> providers) {
        this.roleRepository = roleRepository;
        this.providers = providers;
    }

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        if (roleRepository.existsByCodeIsNull()) {
            return;
        }

        List<Role> roles = providers.stream()
                .flatMap(provider -> provider.getSampleRoles().stream()
                        .map(sampleRole -> toRole(provider.getNamespace(), sampleRole)))
                .toList();

        if (roles.isEmpty()) {
            return;
        }

        roleRepository.saveAll(roles);
        log.info("{} sample roles initialized", roles.size());
    }

    private static Role toRole(String namespace, SampleRole sampleRole) {
        Role role = new Role();
        role.setNamespace(namespace);
        role.setTranslations(sampleRole.texts().entrySet().stream()
                .map(entry -> new RoleTranslation(entry.getKey(), entry.getValue().name(), entry.getValue().description()))
                .collect(Collectors.toSet()));
        role.setPermissions(new HashSet<>(sampleRole.permissions()));
        return role;
    }
}
