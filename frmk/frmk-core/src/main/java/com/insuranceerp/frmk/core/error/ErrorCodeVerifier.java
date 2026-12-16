package com.insuranceerp.frmk.core.error;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * 에러 코드 enum이 규칙을 지키는지 검사한다. 서비스는 단위 테스트에서 호출한다.
 *
 * <pre>{@code
 * @Test
 * void 에러_코드_규칙() {
 *     ErrorCodeVerifier.verify(CommErrorCode.class, "COMM");
 * }
 * }</pre>
 *
 * <p>검사: 코드가 {@code {약어}_{enum 상수 이름}}과 같음, UPPER_SNAKE_CASE, 코드 중복 없음, 상태 400~599, 메시지 비어 있지 않음.
 * 상수 이름을 바꾸면 응답 코드(API 계약)가 바뀌므로, 코드를 함께 고치지 않으면 여기서 실패한다.
 */
public final class ErrorCodeVerifier {

    /** 서비스 약어: 영문 대문자 2~5자 */
    private static final Pattern PREFIX_PATTERN = Pattern.compile("[A-Z]{2,5}");

    private ErrorCodeVerifier() {}

    /**
     * 서비스 에러 코드 enum을 검사한다. 위반이 있으면 위반 목록 전체를 담아 {@link IllegalStateException}을 던진다.
     *
     * @param prefix 서비스 약어. 예: {@code COMM}
     */
    public static <E extends Enum<E> & ErrorCode> void verify(Class<E> enumClass, String prefix) {
        if (prefix == null || !PREFIX_PATTERN.matcher(prefix).matches()) {
            throw new IllegalArgumentException("서비스 약어는 영문 대문자 2~5자여야 합니다: " + prefix);
        }
        check(enumClass, e -> prefix + "_" + e.name());
    }

    /** frmk 공통 코드용. 약어 없이 코드가 상수 이름과 같아야 한다. */
    static <E extends Enum<E> & ErrorCode> void verifyWithoutPrefix(Class<E> enumClass) {
        check(enumClass, Enum::name);
    }

    private static <E extends Enum<E> & ErrorCode> void check(Class<E> enumClass, Function<E, String> expectedCode) {
        List<String> violations = new ArrayList<>();
        Set<String> codes = new HashSet<>();

        for (E e : enumClass.getEnumConstants()) {
            String code = e.code();
            String expected = expectedCode.apply(e);
            if (code == null || !ErrorCode.CODE_PATTERN.matcher(code).matches()) {
                violations.add(e.name() + ": 코드가 UPPER_SNAKE_CASE가 아님 (" + code + ")");
            } else if (!code.equals(expected)) {
                violations.add(e.name() + ": 코드가 " + expected + "이어야 함 (" + code + ")");
            }
            if (code != null && !codes.add(code)) {
                violations.add(e.name() + ": 코드 중복 (" + code + ")");
            }
            if (e.status() < 400 || e.status() > 599) {
                violations.add(e.name() + ": 상태가 400~599가 아님 (" + e.status() + ")");
            }
            if (e.messageTemplate() == null || e.messageTemplate().isBlank()) {
                violations.add(e.name() + ": 메시지가 비어 있음");
            }
        }
        if (!violations.isEmpty()) {
            throw new IllegalStateException(
                    enumClass.getSimpleName() + " 에러 코드 규칙 위반:\n- " + String.join("\n- ", violations));
        }
    }
}
