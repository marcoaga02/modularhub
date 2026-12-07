package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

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
        Stream.concat(Stream.of(SecurityConstants.ADMIN_ROLE_CODE), providers.stream().map(PermissionProvider::getNamespace))
                .forEach(this::createOrAlign);
    }

    private void createOrAlign(String code) {
        String name = SecurityConstants.SYSTEM_ROLE_NAME_PREFIX + code;
        Optional<Role> existing = roleRepository.findByCode(code);

        if (existing.isEmpty()) {
            Role role = new Role();
            role.setCode(code);
            role.setName(name);
            roleRepository.save(role);
            log.info("System role {} initialized", code);
            return;
        }

        Role role = existing.get();
        if (!name.equals(role.getName())) {
            role.setName(name);
            roleRepository.save(role);
            log.info("System role {} renamed to {}", code, name);
        }
    }
}
