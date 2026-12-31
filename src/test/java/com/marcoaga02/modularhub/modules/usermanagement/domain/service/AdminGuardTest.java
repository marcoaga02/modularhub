package com.marcoaga02.modularhub.modules.usermanagement.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.UserManagementExceptionCodes;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.AdminRequiredException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.LastAdminException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminGuardTest {

    private static final String ADMIN = "ADMIN";

    @Mock
    private AccountService accountService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    private AdminGuard adminGuard;

    private User targetUser;

    @BeforeEach
    void setUp() {
        adminGuard = new AdminGuard(accountService, userRepository, roleRepository);
        targetUser = user("target", Language.EN);
    }

    @Nested
    class RequireCanManage {

        @Test
        void requireCanManage_shouldPassWithoutCheckingTheCurrentUser_whenTheUserIsNotAdmin() {
            targetUser.getRoles().add(role("custom"));

            assertThatCode(() -> adminGuard.requireCanManage(targetUser)).doesNotThrowAnyException();

            verifyNoInteractions(accountService);
        }

        @Test
        void requireCanManage_shouldPass_whenAnAdminManagesAnAdmin() {
            targetUser.getRoles().add(adminRole());
            mockCurrentUserAdmin(true);

            assertThatCode(() -> adminGuard.requireCanManage(targetUser)).doesNotThrowAnyException();

            verify(accountService).isCurrentUserAdmin();
        }

        @Test
        void requireCanManage_shouldThrowAdminRequiredException_whenANonAdminManagesAnAdmin() {
            targetUser.getRoles().add(adminRole());
            mockCurrentUserAdmin(false);

            assertAdminRequired(() -> adminGuard.requireCanManage(targetUser));
        }

        @Test
        void requireCanManage_shouldThrowAdminRequiredException_whenANonAdminManagesADisabledAdmin() {
            targetUser.getRoles().add(adminRole());
            targetUser.setEnabled(false);
            mockCurrentUserAdmin(false);

            assertAdminRequired(() -> adminGuard.requireCanManage(targetUser));
        }
    }

    @Nested
    class RequireCanAssign {

        @Test
        void requireCanAssign_shouldPassWithoutCheckingTheCurrentUser_whenTheAdminRoleIsNotRequested() {
            Set<Role> roles = Set.of(role("custom"));

            assertThatCode(() -> adminGuard.requireCanAssign(roles, targetUser)).doesNotThrowAnyException();

            verifyNoInteractions(accountService);
        }

        @Test
        void requireCanAssign_shouldPass_whenAnAdminAssignsTheAdminRole() {
            Set<Role> roles = Set.of(role("custom"), adminRole());
            mockCurrentUserAdmin(true);

            assertThatCode(() -> adminGuard.requireCanAssign(roles, targetUser)).doesNotThrowAnyException();

            verify(accountService).isCurrentUserAdmin();
        }

        @Test
        void requireCanAssign_shouldThrowAdminRequiredException_whenANonAdminAssignsTheAdminRole() {
            Set<Role> roles = Set.of(role("custom"), adminRole());
            mockCurrentUserAdmin(false);

            assertAdminRequired(() -> adminGuard.requireCanAssign(roles, targetUser));
        }
    }

    @Nested
    class RequireAnotherActiveAdmin {

        @Test
        void requireAnotherActiveAdmin_shouldLockTheAdminRoleBeforeCounting_whenAnotherActiveAdminExists() {
            mockOtherActiveAdmins(1L);

            assertThatCode(() -> adminGuard.requireAnotherActiveAdmin(targetUser)).doesNotThrowAnyException();

            InOrder inOrder = inOrder(roleRepository, userRepository);
            inOrder.verify(roleRepository).findWithLockByCode(ADMIN);
            inOrder.verify(userRepository)
                    .countByRolesCodeAndEnabledTrueAndDeletedOnIsNullAndIdNot(ADMIN, targetUser.getId());
        }

        @Test
        void requireAnotherActiveAdmin_shouldThrowLastAdminException_whenNoOtherActiveAdminExists() {
            mockOtherActiveAdmins(0L);

            assertThatThrownBy(() -> adminGuard.requireAnotherActiveAdmin(targetUser))
                    .isInstanceOfSatisfying(LastAdminException.class, ex ->
                            assertThat(ex.getErrorCode())
                                    .isEqualTo(UserManagementExceptionCodes.Model.User.LAST_ADMIN));
        }

        private void mockOtherActiveAdmins(long count) {
            when(userRepository.countByRolesCodeAndEnabledTrueAndDeletedOnIsNullAndIdNot(ADMIN, targetUser.getId()))
                    .thenReturn(count);
        }
    }

    private void mockCurrentUserAdmin(boolean admin) {
        when(accountService.isCurrentUserAdmin()).thenReturn(admin);
    }

    private static void assertAdminRequired(ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(AdminRequiredException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(UserManagementExceptionCodes.Model.User.ADMIN_REQUIRED));
    }
}
