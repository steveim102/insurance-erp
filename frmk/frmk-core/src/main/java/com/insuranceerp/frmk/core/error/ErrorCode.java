package com.insuranceerp.frmk.core.error;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 업무 에러 코드. 서비스마다 enum으로 구현한다 (api.md §1.2 규칙 3).
 *
 * <pre>{@code
 * public enum CommErrorCode implements ErrorCode {
 *     ALREADY_CLOSED("COMM_ALREADY_CLOSED", 409, "{0} 수당은 이미 마감되었습니다.");
 *     ...
 * }
 * }</pre>
 *
 * <p>코드는 {@code {서비스 약어}_{enum 상수 이름}}이다. 응답으로 나가는 API 계약이므로 상수 이름을 바꾸면 코드도 바뀐다.
 * {@link ErrorCodeVerifier}가 둘이 맞는지 검사한다.
 *
 * <p>메시지 템플릿은 {@link MessageFormat} 형식이다. {@code {0}}, {@code {1}} 자리에 인자가 들어간다. 작은따옴표는
 * {@code ''}로 두 번 쓴다. 한 번만 쓰면 MessageFormat이 인용 부호로 처리해 문구가 사라진다.
 */
public interface ErrorCode {

    /** 영문 대문자·숫자와 밑줄(UPPER_SNAKE_CASE) */
    Pattern CODE_PATTERN = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*");

    /** 업무 에러 코드. 예: {@code COMM_ALREADY_CLOSED} */
    String code();

    /** HTTP 상태 코드 (400~599). 응답 상태는 이 값을 따른다 */
    int status();

    /** 메시지 템플릿. 예: {@code {0} 수당은 이미 마감되었습니다.} */
    String messageTemplate();

    /** 템플릿에 인자를 넣은 메시지. 응답의 {@code detail}이 된다 */
    default String message(Object... args) {
        return new MessageFormat(messageTemplate(), Locale.KOREA).format(args == null ? new Object[0] : args);
    }
}
