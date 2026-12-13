package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.systemRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemRoleInitializerTest {

    private static final DefaultApplicationArguments ARGS = new DefaultApplicationArguments();
    private static final String CORE = CorePermissions.NAMESPACE;
    private static final String USERS = "USER_MANAGEMENT";

    @Mock
    private RoleRepository roleRepository;

    private SystemRoleInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new SystemRoleInitializer(roleRepository, List.of(provider(CORE), provider(USERS)));
    }

    @Test
    void run_shouldCreateTheAdminRoleInTheCoreAndOneSystemRolePerProviderInItsNamespace_whenNoneExists() {
        when(roleRepository.findByCode(any())).thenReturn(Optional.empty());

        initializer.run(ARGS);

        ArgumentCaptor<Role> saved = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository, times(3)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(Role::getCode, Role::getNamespace, Role::isSystem)
                .containsExactly(
                        tuple(SecurityConstants.ADMIN_ROLE_CODE, CorePermissions.NAMESPACE, true),
                        tuple(CORE, CORE, true),
                        tuple(USERS, USERS, true));
        assertThat(saved.getAllValues()).allSatisfy(role -> assertThat(role.getPermissions()).isEmpty());
    }

    @Test
    void run_shouldGiveTheAdminRoleItsDeclaredTexts() {
        when(roleRepository.findByCode(any())).thenReturn(Optional.empty());

        initializer.run(ARGS);

        ArgumentCaptor<Role> saved = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository, times(3)).save(saved.capture());
        assertThat(saved.getAllValues().getFirst().getTranslations())
                .containsExactlyInAnyOrderElementsOf(translationsOf(SecurityConstants.ADMIN_ROLE_TEXTS));
    }

    @Test
    void run_shouldGiveEachProviderRoleTheTextsDeclaredByItsProvider() {
        when(roleRepository.findByCode(any())).thenReturn(Optional.empty());

        initializer.run(ARGS);

        ArgumentCaptor<Role> saved = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository, times(3)).save(saved.capture());
        assertThat(saved.getAllValues().getLast().getTranslations())
                .containsExactlyInAnyOrder(
                        new RoleTranslation(Language.EN, "name-" + USERS, "description-" + USERS),
                        new RoleTranslation(Language.IT, "nome-" + USERS, "descrizione-" + USERS));
    }

    @Test
    void run_shouldCreateOnlyTheMissingSystemRoles_whenSomeAlreadyExist() {
        when(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Optional.of(alignedAdmin()));
        when(roleRepository.findByCode(CORE)).thenReturn(Optional.empty());
        when(roleRepository.findByCode(USERS)).thenReturn(Optional.of(alignedProviderRole(USERS)));

        initializer.run(ARGS);

        ArgumentCaptor<Role> saved = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository).save(saved.capture());
        assertThat(saved.getValue().getCode()).isEqualTo(CORE);
    }

    @Test
    void run_shouldAlignTheTranslationsInsideTheSameCollection_whenTheyDifferFromTheDeclaredTexts() {
        Role core = systemRole(CORE);
        Set<RoleTranslation> managedTranslations = core.getTranslations();
        when(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Optional.of(alignedAdmin()));
        when(roleRepository.findByCode(CORE)).thenReturn(Optional.of(core));
        when(roleRepository.findByCode(USERS)).thenReturn(Optional.of(alignedProviderRole(USERS)));

        initializer.run(ARGS);

        assertThat(core.getTranslations())
                .isSameAs(managedTranslations)
                .containsExactlyInAnyOrderElementsOf(providerTranslations(CORE));
        verify(roleRepository).save(core);
        verify(roleRepository, times(1)).save(any());
    }

    @Test
    void run_shouldNotSaveAnything_whenEverySystemRoleIsAlreadyAligned() {
        when(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Optional.of(alignedAdmin()));
        when(roleRepository.findByCode(CORE)).thenReturn(Optional.of(alignedProviderRole(CORE)));
        when(roleRepository.findByCode(USERS)).thenReturn(Optional.of(alignedProviderRole(USERS)));

        initializer.run(ARGS);

        verify(roleRepository, never()).save(any());
    }

    private static Role alignedAdmin() {
        Role admin = systemRole(SecurityConstants.ADMIN_ROLE_CODE);
        admin.setTranslations(new HashSet<>(translationsOf(SecurityConstants.ADMIN_ROLE_TEXTS)));
        return admin;
    }

    private static Role alignedProviderRole(String namespace) {
        Role role = systemRole(namespace);
        role.setTranslations(new HashSet<>(providerTranslations(namespace)));
        return role;
    }

    private static Set<RoleTranslation> providerTranslations(String namespace) {
        return translationsOf(texts(namespace));
    }

    private static Set<RoleTranslation> translationsOf(Map<Language, RoleText> texts) {
        Set<RoleTranslation> translations = new HashSet<>();
        texts.forEach((language, text) -> translations.add(new RoleTranslation(language, text.name(), text.description())));
        return translations;
    }

    private static Map<Language, RoleText> texts(String namespace) {
        return Map.of(
                Language.EN, new RoleText("name-" + namespace, "description-" + namespace),
                Language.IT, new RoleText("nome-" + namespace, "descrizione-" + namespace));
    }

    private static PermissionProvider provider(String namespace) {
        PermissionProvider provider = mock(PermissionProvider.class);
        when(provider.getNamespace()).thenReturn(namespace);
        when(provider.getSystemRoleTexts()).thenReturn(texts(namespace));
        return provider;
    }
}
