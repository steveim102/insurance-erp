package com.insuranceerp.frmk.web.user;

import java.util.Objects;
import java.util.Set;

/**
 * 현재 요청의 사용자. gateway가 넘긴 내부 헤더에서 만든다 ({@code UserHeaders}).
 *
 * @param userId 사용자 ID
 * @param roles 역할 목록. 없으면 빈 집합
 */
public record UserContext(String userId, Set<String> roles) {

    public UserContext {
        Objects.requireNonNull(userId, "userId");
        roles = Set.copyOf(roles);
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
