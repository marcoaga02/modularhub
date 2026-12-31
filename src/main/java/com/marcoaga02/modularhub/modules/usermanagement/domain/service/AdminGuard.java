package com.marcoaga02.modularhub.modules.usermanagement.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.AdminRequiredException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.LastAdminException;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class AdminGuard {

    private final AccountService accountService;

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    public AdminGuard(AccountService accountService, UserRepository userRepository, RoleRepository roleRepository) {
        this.accountService = accountService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    public void requireCanManage(User user) {
        if (user.isAdmin()) {
            requireCurrentUserIsAdmin(user);
        }
    }

    public void requireCanAssign(Set<Role> roles, User user) {
        if (roles.stream().anyMatch(Role::isAdmin)) {
            requireCurrentUserIsAdmin(user);
        }
    }

    public void requireAnotherActiveAdmin(User user) {
        roleRepository.findWithLockByCode(SecurityConstants.ADMIN_ROLE_CODE);

        if (userRepository.countByRolesCodeAndEnabledTrueAndDeletedOnIsNullAndIdNot(
                SecurityConstants.ADMIN_ROLE_CODE, user.getId()) == 0) {
            throw new LastAdminException(user.getUuid());
        }
    }

    private void requireCurrentUserIsAdmin(User user) {
        if (!accountService.isCurrentUserAdmin()) {
            throw new AdminRequiredException(user.getUuid());
        }
    }
}
