package com.insuranceerp.frmk.core.error;

/**
 * 외부 시스템 장애·예상하지 못한 상태처럼 사용자가 고칠 수 없는 오류. 5xx 에러 코드와 함께 던진다.
 *
 * <p>원인 예외(cause)는 로그에만 남고 응답 본문에는 나가지 않는다 (api.md §1.2).
 *
 * <pre>{@code
 * throw new SystemException(BaseErrorCode.SERVICE_UNAVAILABLE, e);
 * }</pre>
 */
public class SystemException extends FrmkException {

    /** {@link BaseErrorCode#SYSTEM_ERROR}로 감싼다. */
    public SystemException(Throwable cause) {
        super(BaseErrorCode.SYSTEM_ERROR, cause);
    }

    public SystemException(ErrorCode errorCode, Object... args) {
        super(errorCode, null, args);
    }

    public SystemException(ErrorCode errorCode, Throwable cause, Object... args) {
        super(errorCode, cause, args);
    }
}
