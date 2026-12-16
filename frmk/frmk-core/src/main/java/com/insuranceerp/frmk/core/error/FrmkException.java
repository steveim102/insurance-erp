package com.insuranceerp.frmk.core.error;

import java.util.Objects;

/**
 * 에러 코드를 가진 예외의 부모. 직접 던지지 않고 {@link BusinessException} 또는 {@link SystemException}을 던진다.
 *
 * <p>frmk-web의 예외 처리기가 {@link ErrorCode#status()}와 메시지로 ProblemDetail 응답을 만든다 (api.md §1.2).
 */
public abstract class FrmkException extends RuntimeException {

    private final transient ErrorCode errorCode;
    private final transient Object[] args;

    protected FrmkException(ErrorCode errorCode, Throwable cause, Object... args) {
        super(Objects.requireNonNull(errorCode, "errorCode").message(args), cause);
        this.errorCode = errorCode;
        this.args = args == null ? new Object[0] : args.clone();
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /** 메시지에 넣은 인자. 원본을 바꾸지 못하게 복사본을 준다 */
    public Object[] getArgs() {
        return args.clone();
    }
}
