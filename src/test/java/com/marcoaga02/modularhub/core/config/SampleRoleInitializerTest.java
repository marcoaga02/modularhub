package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.SampleRole;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SampleRoleInitializerTest {

    private static final DefaultApplicationArguments ARGS = new DefaultApplicationArguments();
    private static final SampleRole VIEWER = sampleRole("Viewer", "USER_READ");
    private static final SampleRole EDITOR = sampleRole("Editor", "USER_UPDATE", "USER_PASSWORD_RESET");
    private static final SampleRole REPORTER = sampleRole("Reporter", "REPORT_READ");

    @Mock
    private RoleRepository roleRepository;

    @Test
    void run_shouldSaveNothing_whenACustomRoleAlreadyExists() {
        PermissionProvider provider = mock(PermissionProvider.class);
        when(roleRepository.existsByCodeIsNull()).thenReturn(true);

        new SampleRoleInitializer(roleRepository, List.of(provider)).run(ARGS);

        verify(roleRepository, never()).saveAll(anyList());
        verifyNoInteractions(provider);
    }

    @Test
    void run_shouldSaveTheSampleRolesOfEveryProvider_whenNoCustomRoleExists() {
        when(roleRepository.existsByCodeIsNull()).thenReturn(false);

        new SampleRoleInitializer(roleRepository, List.of(provider(VIEWER, EDITOR), provider(REPORTER))).run(ARGS);

        assertThat(captureSavedRoles())
                .extracting(Role::getCode, Role::getTranslations, Role::getPermissions)
                .containsExactly(
                        expected(VIEWER),
                        expected(EDITOR),
                        expected(REPORTER));
    }

    @Test
    void run_shouldSaveNothing_whenNoProviderDeclaresSampleRoles() {
        when(roleRepository.existsByCodeIsNull()).thenReturn(false);

        new SampleRoleInitializer(roleRepository, List.of(provider())).run(ARGS);

        verify(roleRepository, never()).saveAll(any());
    }

    @SuppressWarnings("unchecked")
    private List<Role> captureSavedRoles() {
        ArgumentCaptor<List<Role>> captor = ArgumentCaptor.forClass(List.class);
        verify(roleRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    private static Tuple expected(SampleRole sampleRole) {
        String name = sampleRole.texts().get(Language.EN).name();
        return tuple(null, Set.of(
                new RoleTranslation(Language.IT, name, "description-" + name),
                new RoleTranslation(Language.EN, name, "description-" + name)), sampleRole.permissions());
    }

    private static PermissionProvider provider(SampleRole... sampleRoles) {
        PermissionProvider provider = mock(PermissionProvider.class);
        when(provider.getSampleRoles()).thenReturn(List.of(sampleRoles));
        return provider;
    }

    private static SampleRole sampleRole(String name, String... permissions) {
        RoleText text = new RoleText(name, "description-" + name);
        return new SampleRole(Map.of(Language.IT, text, Language.EN, text), Set.of(permissions));
    }
}
