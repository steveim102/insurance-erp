package com.insuranceerp.frmk.core.user;

import java.util.Objects;
import java.util.Set;

/**
 * 현재 작업의 사용자. HTTP 요청은 gateway가 넘긴 내부 헤더({@link UserHeaders})에서 만들고, 배치·이벤트 수신은 frmk가 시스템
 * 사용자로 만든다.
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
