package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.mapper.RoleMapper;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class RoleService {

    private static final Comparator<Role> SYSTEM_FIRST_THEN_NAME = Comparator
            .comparing(Role::isSystem, Comparator.reverseOrder())
            .thenComparing(Role::getName, String.CASE_INSENSITIVE_ORDER);

    private final RoleRepository roleRepository;

    private final RoleMapper roleMapper;

    public RoleService(RoleRepository roleRepository, RoleMapper roleMapper) {
        this.roleRepository = roleRepository;
        this.roleMapper = roleMapper;
    }

    @Transactional(readOnly = true)
    public List<RoleSummaryDTO> getAssignableRoles() {
        return roleRepository.findAll().stream()
                .sorted(SYSTEM_FIRST_THEN_NAME)
                .map(roleMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponseDTO> getAllRoles() {
        // TODO ruoli ordinati con SYSTEM_FIRST_THEN_NAME e mappati in RoleResponseDTO (permessi dei ruoli di sistema calcolati a runtime)
        throw new UnsupportedOperationException("TODO");
    }

    @Transactional(readOnly = true)
    public RoleResponseDTO getRoleByUuid(String uuid) {
        // TODO findByUuid, RoleNotFoundException se non esiste
        throw new UnsupportedOperationException("TODO");
    }

    @Transactional
    public RoleResponseDTO createRole(RoleRequestDTO request) {
        // TODO validare nome (no prefisso SYSTEM_ case-insensitive, unico) e permessi (solo del catalogo), poi salvare
        throw new UnsupportedOperationException("TODO");
    }

    @Transactional
    public RoleResponseDTO updateRole(String uuid, RoleRequestDTO request) {
        // TODO ruolo esistente e non di sistema, stesse validazioni della create (unicità escludendo il ruolo stesso)
        throw new UnsupportedOperationException("TODO");
    }

    @Transactional
    public void deleteRole(String uuid) {
        // TODO ruolo esistente, non di sistema e non assegnato a nessun utente
        throw new UnsupportedOperationException("TODO");
    }
}
