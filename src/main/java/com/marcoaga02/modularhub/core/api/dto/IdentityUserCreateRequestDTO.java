package com.marcoaga02.modularhub.core.api.dto;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
public class IdentityUserCreateRequestDTO {

    private String username;

    private String email;

    private String firstName;

    private String lastName;

    private Boolean enabled;

    private Boolean emailVerified;

    private String password;


}
