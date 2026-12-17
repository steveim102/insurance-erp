package com.insuranceerp.frmk.core.user;

/**
 * gateway가 도메인 서비스에 사용자 정보를 넘기는 내부 헤더 (ADR 0004, api.md §1.5).
 *
 * <p>gateway는 JWT를 검증한 뒤 클라이언트가 보낸 같은 이름의 헤더를 지우고 이 헤더를 넣는다. 서비스는 이 헤더만 믿으므로, 서비스는
 * gateway를 거치지 않고는 접근할 수 없는 내부망에 둔다.
 */
public final class UserHeaders {

    /** 사용자 ID. 예: {@code A0011} */
    public static final String USER_ID = "X-User-Id";

    /** 역할 목록. 쉼표로 구분한다. 예: {@code AGENT,MANAGER} */
    public static final String USER_ROLES = "X-User-Roles";

    private UserHeaders() {}
}
