package com.insuranceerp.frmk.core.user;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import java.util.Optional;

/**
 * 현재 스레드의 사용자를 꺼낸다.
 *
 * <pre>{@code
 * String userId = UserContextHolder.require().userId();
 * UserContextHolder.requireRole("MANAGER");
 * }</pre>
 *
 * <p>값은 frmk가 채우고 지운다. HTTP 요청은 frmk-web 필터가 사용자 헤더로 채운다. 배치·이벤트 수신처럼 요청이 없는 작업은 그 작업을
 * 실행하는 frmk 모듈이 시스템 사용자를 넣는다. frmk-data는 이 값으로 감사 컬럼(생성자·변경자)을 채운다.
 *
 * <p>Spring에 의존하지 않도록 core에 둔다. web·data·batch 어디서나 같은 값을 본다 (ADR 0007).
 */
public final class UserContextHolder {

    private static final ThreadLocal<UserContext> CURRENT = new ThreadLocal<>();

    private UserContextHolder() {}

    /** 사용자. 사용자 헤더 없이 들어온 요청이거나, 사용자를 넣지 않은 스레드면 비어 있다. */
    public static Optional<UserContext> get() {
        return Optional.ofNullable(CURRENT.get());
    }

    /** 사용자. 없으면 {@link BaseErrorCode#UNAUTHORIZED}(401). */
    public static UserContext require() {
        return get().orElseThrow(() -> new BusinessException(BaseErrorCode.UNAUTHORIZED));
    }

    /** 역할이 있는 사용자. 사용자가 없으면 401, 역할이 없으면 {@link BaseErrorCode#ACCESS_DENIED}(403). */
    public static UserContext requireRole(String role) {
        UserContext user = require();
        if (!user.hasRole(role)) {
            throw new BusinessException(BaseErrorCode.ACCESS_DENIED);
        }
        return user;
    }

    /**
     * 현재 스레드에 사용자를 넣는다. frmk 전용이다. 서비스 코드가 부르면 감사 컬럼을 다른 사용자로 위조할 수 있다.
     *
     * <p>넣은 쪽이 작업이 끝나면 {@code finally}에서 {@link #clear()}를 부른다. 스레드 풀이 스레드를 재사용하므로 지우지 않으면 다음
     * 작업에 남는다.
     */
    public static void set(UserContext user) {
        CURRENT.set(user);
    }

    /** 현재 스레드의 사용자를 지운다. frmk 전용이다. */
    public static void clear() {
        CURRENT.remove();
    }
}
