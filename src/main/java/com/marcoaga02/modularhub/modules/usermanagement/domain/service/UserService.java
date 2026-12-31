package com.marcoaga02.modularhub.modules.usermanagement.domain.service;

import com.marcoaga02.modularhub.core.api.dto.AuditDTO;
import com.marcoaga02.modularhub.core.api.dto.IdentityUserCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.IdentityUserUpdateRequestDTO;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.domain.event.UserDeletedEvent;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.core.domain.service.IdentityService;
import com.marcoaga02.modularhub.core.domain.service.UserAccountService;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserCreateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserCriteriaDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserResponseDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserRolesUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.UserAlreadyExistsException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.UserNotFoundException;
import com.marcoaga02.modularhub.modules.usermanagement.api.mapper.UserMapper;
import com.marcoaga02.modularhub.modules.usermanagement.domain.repository.specification.UserSpecification;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final Boolean EMAIL_VERIFIED = true;

    private final UserRepository userRepository;

    private final UserMapper userMapper;

    private final IdentityService identityService;

    private final AccountService accountService;

    private final UserAccountService userAccountService;

    private final RoleRepository roleRepository;

    private final AdminGuard adminGuard;

    private final ApplicationEventPublisher eventPublisher;

    public UserService(UserRepository userRepository, UserMapper userMapper, IdentityService identityService,
                       AccountService accountService, UserAccountService userAccountService,
                       RoleRepository roleRepository, AdminGuard adminGuard,
                       ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.identityService = identityService;
        this.accountService = accountService;
        this.userAccountService = userAccountService;
        this.roleRepository = roleRepository;
        this.adminGuard = adminGuard;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public Page<UserResponseDTO> getAllUsers(UserCriteriaDTO criteria, Pageable pageable) {
        Page<User> pageResult = userRepository.findAll(
                UserSpecification.byCriteria(criteria),
                pageable
        );

        return pageResult.map(userMapper::toDto);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUserByUuid(String uuid) {
        User user = findUserOrElseThrow(uuid);

        AuditDTO auditDto = new AuditDTO();
        auditDto.setCreatedOn(user.getCreatedOn());
        auditDto.setCreatedBy(userAccountService.resolveFullName(user.getCreatedBy()));
        auditDto.setUpdatedOn(user.getUpdatedOn());
        auditDto.setUpdatedBy(userAccountService.resolveFullName(user.getUpdatedBy()));

        UserResponseDTO dto = userMapper.toDto(user);
        dto.setAudit(auditDto);

        return dto;
    }

    @Transactional
    public UserResponseDTO createUser(UserCreateRequestDTO dto) {
        String taxIdNumber = normalizeTaxIdNumber(dto.getTaxIdNumber());
        dto.setTaxIdNumber(taxIdNumber);

        if (existsActiveUserWithSameTaxIdNumber(taxIdNumber)) {
            throw UserAlreadyExistsException.taxIdNumber(taxIdNumber);
        }

        if (existsActiveUserWithSameUsername(dto.getUsername())) {
            throw UserAlreadyExistsException.username(dto.getUsername());
        }

        if (existsActiveUserWithSameEmail(dto.getEmail())) {
            throw UserAlreadyExistsException.email(dto.getEmail());
        }

        User user = new User();

        userMapper.updateEntity(dto, user);

        IdentityUserCreateRequestDTO userRequestDTO = new IdentityUserCreateRequestDTO(
                dto.getUsername(),
                dto.getEmail(),
                dto.getFirstname(),
                dto.getLastname(),
                dto.getEnabled(),
                EMAIL_VERIFIED,
                dto.getPassword()
        );

        String identityId = identityService.createUser(userRequestDTO);
        rollbackIdentityUserOnTransactionRollback(identityId);

        user.setIdentityId(identityId);

        return userMapper.toDto(userRepository.saveAndFlush(user));
    }

    @Transactional
    public UserResponseDTO updateUser(String uuid, UserUpdateRequestDTO dto) {
        User user = findUserOrElseThrow(uuid);
        adminGuard.requireCanManage(user);

        String taxIdNumber = normalizeTaxIdNumber(dto.getTaxIdNumber());
        dto.setTaxIdNumber(taxIdNumber);

        if (!Objects.equals(user.getTaxIdNumber(), taxIdNumber)
                && existsActiveUserWithSameTaxIdNumber(taxIdNumber)
        ) {
            throw UserAlreadyExistsException.taxIdNumber(taxIdNumber);
        }

        if (!Objects.equals(user.getUsername(), dto.getUsername())
                && existsActiveUserWithSameUsername(dto.getUsername())
        ) {
            throw UserAlreadyExistsException.username(dto.getUsername());
        }

        if (!Objects.equals(user.getEmail(), dto.getEmail())
                && existsActiveUserWithSameEmail(dto.getEmail())
        ) {
            throw UserAlreadyExistsException.email(dto.getEmail());
        }

        boolean wasActiveAdmin = user.isActiveAdmin();

        userMapper.updateEntity(dto, user);
        requireAnotherActiveAdminIfDemoted(user, wasActiveAdmin);

        userRepository.flush();

        IdentityUserUpdateRequestDTO userRequestDTO = new IdentityUserUpdateRequestDTO(
                dto.getUsername(),
                dto.getEmail(),
                dto.getFirstname(),
                dto.getLastname(),
                dto.getEnabled()
        );

        identityService.updateUser(user.getIdentityId(), userRequestDTO);

        return userMapper.toDto(user);
    }

    @Transactional
    public UserResponseDTO updateUserRoles(String uuid, UserRolesUpdateRequestDTO dto) {
        User user = findUserOrElseThrow(uuid);
        adminGuard.requireCanManage(user);

        boolean wasActiveAdmin = user.isActiveAdmin();

        Set<Role> roles = findRolesOrElseThrow(dto.getRoleIds());
        adminGuard.requireCanAssign(roles, user);

        user.setRoles(roles);
        requireAnotherActiveAdminIfDemoted(user, wasActiveAdmin);

        return userMapper.toDto(user);
    }

    @Transactional
    public void deleteUser(String uuid) {
        User user = findUserOrElseThrow(uuid);
        adminGuard.requireCanManage(user);

        if (user.isActiveAdmin()) {
            adminGuard.requireAnotherActiveAdmin(user);
        }

        user.getRoles().clear();
        user.setDeletedBy(accountService.getCurrentIdentityId());
        user.setDeletedOn(OffsetDateTime.now());
        eventPublisher.publishEvent(new UserDeletedEvent(user));
        userRepository.flush();

        identityService.deleteUser(user.getIdentityId());
    }

    @Transactional(readOnly = true)
    public void resetPassword(String uuid) {
        User user = findUserOrElseThrow(uuid);
        adminGuard.requireCanManage(user);

        identityService.resetPassword(user.getIdentityId());
    }

    private User findUserOrElseThrow(String uuid) {
        return userRepository.findByUuidAndDeletedOnIsNull(uuid)
                .orElseThrow(() -> new UserNotFoundException(uuid));
    }

    private Set<Role> findRolesOrElseThrow(Set<String> roleIds) {
        if (roleIds.isEmpty()) {
            return new HashSet<>();
        }

        List<Role> roles = roleRepository.findAllByUuidIn(roleIds);
        Set<String> foundIds = roles.stream()
                .map(Role::getUuid)
                .collect(Collectors.toSet());

        roleIds.stream()
                .filter(id -> !foundIds.contains(id))
                .findFirst()
                .ifPresent(id -> {
                    throw new RoleNotFoundException(id);
                });

        return new HashSet<>(roles);
    }

    private void requireAnotherActiveAdminIfDemoted(User user, boolean wasActiveAdmin) {
        if (wasActiveAdmin && !user.isActiveAdmin()) {
            adminGuard.requireAnotherActiveAdmin(user);
        }
    }

    private static String normalizeTaxIdNumber(String taxIdNumber) {
        return taxIdNumber.strip().toUpperCase(Locale.ROOT);
    }

    private boolean existsActiveUserWithSameTaxIdNumber(String taxIdNumber) {
        return userRepository.findByTaxIdNumberAndDeletedOnIsNull(taxIdNumber).isPresent();
    }

    private boolean existsActiveUserWithSameUsername(String username) {
        return userRepository.findByUsernameAndDeletedOnIsNull(username).isPresent();
    }

    private boolean existsActiveUserWithSameEmail(String email) {
        return userRepository.findByEmailAndDeletedOnIsNull(email).isPresent();
    }

    private void rollbackIdentityUserOnTransactionRollback(String identityId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    identityService.rollbackCreatedUser(identityId);
                }
            }
        });
    }
}
