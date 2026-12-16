package com.insuranceerp.frmk.core.error;

/**
 * 업무 규칙 위반·대상 없음처럼 예상할 수 있는 오류. 주로 4xx 에러 코드와 함께 던진다.
 *
 * <pre>{@code
 * throw new BusinessException(CommErrorCode.ALREADY_CLOSED, "2026-11월");
 * }</pre>
 */
public class BusinessException extends FrmkException {

    public BusinessException(ErrorCode errorCode, Object... args) {
        super(errorCode, null, args);
    }

    public BusinessException(ErrorCode errorCode, Throwable cause, Object... args) {
        super(errorCode, cause, args);
    }
}
