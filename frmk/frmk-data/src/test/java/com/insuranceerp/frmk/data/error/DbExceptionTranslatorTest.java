package com.insuranceerp.frmk.data.error;

import static org.assertj.core.api.Assertions.assertThat;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import com.insuranceerp.frmk.core.error.SystemException;
import java.sql.BatchUpdateException;
import java.sql.SQLException;
import org.apache.ibatis.mapping.SqlCommandType;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** 실제 DB로는 만들기 어려운 경우를 본다. 일반 경우는 {@code FrmkDataTest}가 PostgreSQL로 본다 */
class DbExceptionTranslatorTest {

    @Test
    void 일괄_실행은_다음_예외의_SQLState를_본다() {
        BatchUpdateException batch = new BatchUpdateException("batch failed", null, 0, new int[0], null);
        batch.setNextException(new SQLException("ERROR: duplicate key", DbExceptionTranslator.UNIQUE_VIOLATION));
        RuntimeException ex = new DataIntegrityViolationException("insert", batch);

        RuntimeException result = DbExceptionTranslator.translate(ex, () -> SqlCommandType.INSERT);

        assertThat(result)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.DUPLICATED));
    }

    @Test
    void FK_위반은_SQL_종류를_알_수_없으면_SYSTEM_ERROR다() {
        RuntimeException ex = new DataIntegrityViolationException(
                "delete", new SQLException("ERROR: fk", DbExceptionTranslator.FOREIGN_KEY_VIOLATION));

        RuntimeException result = DbExceptionTranslator.translate(ex, () -> SqlCommandType.UNKNOWN);

        assertThat(result).isInstanceOf(SystemException.class).hasCause(ex);
    }

    @Test
    void SQLException이_없으면_그대로_돌려준다() {
        RuntimeException ex = new IllegalStateException("boom");

        assertThat(DbExceptionTranslator.translate(ex, () -> SqlCommandType.INSERT))
                .isSameAs(ex);
    }

    @Test
    void 원인이_끝나지_않아도_멈춘다() {
        CyclicException a = new CyclicException();
        CyclicException b = new CyclicException();
        a.next = b;
        b.next = a;

        assertThat(DbExceptionTranslator.translate(a, () -> SqlCommandType.INSERT))
                .isSameAs(a);
    }

    /** getCause()가 서로를 가리키는 예외 */
    static class CyclicException extends RuntimeException {
        CyclicException next;

        @Override
        public synchronized Throwable getCause() {
            return next;
        }
    }
}
