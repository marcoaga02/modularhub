package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCandidateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjectMemberMapper {

    @Mapping(source = "user.uuid", target = "userId")
    @Mapping(source = "user.firstname", target = "firstname")
    @Mapping(source = "user.lastname", target = "lastname")
    @Mapping(source = "user.username", target = "username")
    ProjectMemberResponseDTO toDto(ProjectMember member);

    @Mapping(source = "uuid", target = "userId")
    ProjectMemberCandidateResponseDTO toCandidateDto(User user);

    ProjectRole toRole(ProjectRoleDTO role);

}
