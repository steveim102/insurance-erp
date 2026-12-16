package com.insuranceerp.frmk.core.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ErrorTest {

    /** 서비스 에러 코드 enum의 예 */
    enum SampleErrorCode implements ErrorCode {
        ALREADY_CLOSED("COMM_ALREADY_CLOSED", 409, "{0} 수당은 이미 마감되었습니다."),
        LIMIT_EXCEEDED("COMM_LIMIT_EXCEEDED", 409, "지급 한도 {0}원을 넘었습니다."),
        QUOTED("COMM_QUOTED", 400, "''{0}''은 쓸 수 없는 값입니다.");

        private final String code;
        private final int status;
        private final String messageTemplate;

        SampleErrorCode(String code, int status, String messageTemplate) {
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

    enum BadErrorCode implements ErrorCode {
        BAD_FORMAT("comm-already", 409, "형식 오류"),
        DUPLICATE_A("COMM_DUPLICATE_A", 409, "중복 A"),
        DUPLICATE_B("COMM_DUPLICATE_A", 409, "중복 B"),
        BAD_STATUS("COMM_BAD_STATUS", 200, "상태 오류"),
        BLANK_MESSAGE("COMM_BLANK_MESSAGE", 400, " "),
        OTHER_PREFIX("ORG_OTHER_PREFIX", 404, "다른 약어"),
        RENAMED("COMM_OLD_NAME", 409, "상수 이름만 바꾸고 코드는 그대로 둠");

        private final String code;
        private final int status;
        private final String messageTemplate;

        BadErrorCode(String code, int status, String messageTemplate) {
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

    @Nested
    class Message {

        @Test
        void 인자를_템플릿에_넣는다() {
            assertThat(SampleErrorCode.ALREADY_CLOSED.message("2026-11월")).isEqualTo("2026-11월 수당은 이미 마감되었습니다.");
        }

        @Test
        void 숫자는_천_단위_구분자를_붙인다() {
            System.out.println("a");

            assertThat(SampleErrorCode.LIMIT_EXCEEDED.message(new BigDecimal("1250000")))
                    .isEqualTo("지급 한도 1,250,000원을 넘었습니다.");
        }

        @Test
        void 작은따옴표는_두_번_써야_남는다() {
            assertThat(SampleErrorCode.QUOTED.message("abc")).isEqualTo("'abc'은 쓸 수 없는 값입니다.");
        }

        @Test
        void 인자가_없으면_자리표시자가_그대로_남는다() {
            assertThat(SampleErrorCode.ALREADY_CLOSED.message()).isEqualTo("{0} 수당은 이미 마감되었습니다.");
        }
    }

    @Nested
    class Exceptions {

        @Test
        void BusinessException은_코드와_완성된_메시지를_가진다() {
            BusinessException e = new BusinessException(SampleErrorCode.ALREADY_CLOSED, "2026-11월");

            assertThat(e.getErrorCode()).isEqualTo(SampleErrorCode.ALREADY_CLOSED);
            assertThat(e.getMessage()).isEqualTo("2026-11월 수당은 이미 마감되었습니다.");
            assertThat(e.getArgs()).containsExactly("2026-11월");
            assertThat(e.getCause()).isNull();
        }

        @Test
        void 두번째_인자가_예외면_원인으로_받는다() {
            IOException cause = new IOException("disk");
            BusinessException e = new BusinessException(SampleErrorCode.ALREADY_CLOSED, cause, "2026-11월");
            BusinessException noArgs = new BusinessException(SampleErrorCode.ALREADY_CLOSED, cause);

            assertThat(e.getCause()).isSameAs(cause);
            assertThat(noArgs.getCause()).isSameAs(cause);
            assertThat(noArgs.getArgs()).isEmpty();
        }

        @Test
        void getArgs는_복사본이라_바꿔도_예외는_그대로다() {
            BusinessException e = new BusinessException(SampleErrorCode.ALREADY_CLOSED, "2026-11월");
            e.getArgs()[0] = "바뀜";

            assertThat(e.getArgs()).containsExactly("2026-11월");
        }

        @Test
        void 에러_코드가_null이면_실패한다() {
            assertThatThrownBy(() -> new BusinessException(null)).isInstanceOf(NullPointerException.class);
        }

        @Test
        void SystemException은_원인만_주면_SYSTEM_ERROR다() {
            IOException cause = new IOException("db down");
            SystemException e = new SystemException(cause);

            assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.SYSTEM_ERROR);
            assertThat(e.getErrorCode().status()).isEqualTo(500);
            assertThat(e.getCause()).isSameAs(cause);
            assertThat(e.getMessage()).doesNotContain("db down");
        }

        @Test
        void SystemException에_코드와_원인을_줄_수_있다() {
            IOException cause = new IOException("timeout");
            SystemException e = new SystemException(BaseErrorCode.SERVICE_UNAVAILABLE, cause);

            assertThat(e.getErrorCode().status()).isEqualTo(503);
            assertThat(e.getCause()).isSameAs(cause);
        }
    }

    @Nested
    class Verifier {

        @Test
        void 규칙을_지킨_enum은_통과한다() {
            assertThatCode(() -> ErrorCodeVerifier.verify(SampleErrorCode.class, "COMM"))
                    .doesNotThrowAnyException();
        }

        @Test
        void frmk_공통_코드는_상수_이름_그대로다() {
            assertThatCode(() -> ErrorCodeVerifier.verifyWithoutPrefix(BaseErrorCode.class))
                    .doesNotThrowAnyException();
            assertThat(BaseErrorCode.SYSTEM_ERROR.code()).isEqualTo("SYSTEM_ERROR");
        }

        @Test
        void 범용_코드는_대상을_인자로_받는다() {
            BusinessException notFound = new BusinessException(BaseErrorCode.DATA_NOT_FOUND, "설계사 A0011");
            BusinessException duplicated = new BusinessException(BaseErrorCode.DUPLICATED, "설계사 코드 A0011");

            assertThat(notFound.getMessage()).isEqualTo("설계사 A0011을(를) 찾을 수 없습니다.");
            assertThat(notFound.getErrorCode().status()).isEqualTo(404);
            assertThat(duplicated.getMessage()).isEqualTo("설계사 코드 A0011이(가) 이미 등록되어 있습니다.");
            assertThat(duplicated.getErrorCode().status()).isEqualTo(409);
        }

        @Test
        void 위반을_모두_모아_알린다() {
            assertThatThrownBy(() -> ErrorCodeVerifier.verify(BadErrorCode.class, "COMM"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("BAD_FORMAT: 코드가 UPPER_SNAKE_CASE가 아님")
                    .hasMessageContaining("DUPLICATE_B: 코드가 COMM_DUPLICATE_B이어야 함")
                    .hasMessageContaining("DUPLICATE_B: 코드 중복")
                    .hasMessageContaining("BAD_STATUS: 상태가 400~599가 아님")
                    .hasMessageContaining("BLANK_MESSAGE: 메시지가 비어 있음")
                    .hasMessageContaining("OTHER_PREFIX: 코드가 COMM_OTHER_PREFIX이어야 함")
                    .hasMessageContaining("RENAMED: 코드가 COMM_RENAMED이어야 함");
        }

        @Test
        void 약어_형식이_틀리면_검사하지_않고_실패한다() {
            assertThatThrownBy(() -> ErrorCodeVerifier.verify(SampleErrorCode.class, "comm"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ErrorCodeVerifier.verify(SampleErrorCode.class, "COMMISSION"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
