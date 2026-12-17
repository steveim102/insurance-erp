package com.insuranceerp.frmk.web.user;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import java.util.Optional;

/**
 * 현재 요청의 사용자를 꺼낸다. {@link UserContextFilter}가 요청마다 채우고 끝나면 지운다.
 *
 * <pre>{@code
 * String userId = UserContextHolder.require().userId();
 * UserContextHolder.requireRole("MANAGER");
 * }</pre>
 *
 * <p>요청 스레드에서만 값이 있다. 비동기 작업·배치·이벤트 수신에서는 비어 있다.
 */
public final class UserContextHolder {

    private static final ThreadLocal<UserContext> CURRENT = new ThreadLocal<>();

    private UserContextHolder() {}

    /** 사용자. 사용자 헤더 없이 들어온 요청이면 비어 있다. */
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

    static void set(UserContext user) {
        CURRENT.set(user);
    }

    static void clear() {
        CURRENT.remove();
    }
}
