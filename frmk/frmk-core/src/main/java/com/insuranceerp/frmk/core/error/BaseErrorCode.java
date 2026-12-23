package com.insuranceerp.frmk.core.error;

/**
 * frmk가 직접 쓰는 공통 에러 코드. 서비스의 업무 에러는 서비스별 enum에 둔다.
 *
 * <p>코드는 서비스 약어 없이 enum 상수 이름 그대로다. 서비스 코드는 항상 약어로 시작하므로 겹치지 않는다.
 *
 * <p>서비스가 직접 던져도 되는 범용 코드는 {@link #DATA_NOT_FOUND}, {@link #DUPLICATED} 두 개뿐이다. 나머지는 frmk가 Spring·DB
 * 예외를 바꿀 때 쓴다. 업무 규칙 오류는 서비스 코드로 만든다 (api.md §1.2 공통 코드).
 */
public enum BaseErrorCode implements ErrorCode {
    INVALID_INPUT("INVALID_INPUT", 400, "입력값이 올바르지 않습니다."),
    UNAUTHORIZED("UNAUTHORIZED", 401, "인증이 필요합니다."),
    ACCESS_DENIED("ACCESS_DENIED", 403, "권한이 없습니다."),
    API_NOT_FOUND("API_NOT_FOUND", 404, "요청한 API를 찾을 수 없습니다."),
    /** 인자: 찾는 대상. 예: {@code "설계사 A0011"} */
    DATA_NOT_FOUND("DATA_NOT_FOUND", 404, "{0}을(를) 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED("METHOD_NOT_ALLOWED", 405, "지원하지 않는 요청 방식입니다."),
    /** 인자: 중복된 대상. 예: {@code "설계사 코드 A0011"} */
    DUPLICATED("DUPLICATED", 409, "{0}이(가) 이미 등록되어 있습니다."),
    DATA_IN_USE("DATA_IN_USE", 409, "다른 데이터가 참조하고 있어 삭제할 수 없습니다."),
    PAYLOAD_TOO_LARGE("PAYLOAD_TOO_LARGE", 413, "요청 크기가 허용 범위를 넘었습니다."),
    UNSUPPORTED_MEDIA_TYPE("UNSUPPORTED_MEDIA_TYPE", 415, "지원하지 않는 요청 형식입니다."),
    SYSTEM_ERROR("SYSTEM_ERROR", 500, "시스템 오류가 발생했습니다."),
    SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE", 503, "일시적으로 서비스를 이용할 수 없습니다.");

    private final String code;
    private final int status;
    private final String messageTemplate;

    BaseErrorCode(String code, int status, String messageTemplate) {
        this.code = code;
        this.status = status;
        this.messageTemplate = messageTemplate;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public int status() {
        return status;
    }

    @Override
    public String messageTemplate() {
        return messageTemplate;
    }
}
