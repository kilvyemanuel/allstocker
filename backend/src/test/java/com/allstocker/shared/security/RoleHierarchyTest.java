package com.allstocker.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;

class RoleHierarchyTest {
    @Test
    void adminHerdaOsOutrosPerfis() {
        var perfis = SecurityConfig.roleHierarchy().getReachableGrantedAuthorities(
                AuthorityUtils.createAuthorityList("ROLE_ADMIN"));

        assertThat(perfis).extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_VENDEDOR", "ROLE_CAIXA",
                        "ROLE_ESTOQUISTA", "ROLE_FINANCEIRO");
    }
}
