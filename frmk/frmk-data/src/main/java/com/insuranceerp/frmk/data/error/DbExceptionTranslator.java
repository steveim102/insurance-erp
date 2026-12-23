package com.insuranceerp.frmk.data.error;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import com.insuranceerp.frmk.core.error.FrmkException;
import com.insuranceerp.frmk.core.error.SystemException;
import java.sql.SQLException;
import java.util.function.Supplier;
import org.apache.ibatis.mapping.SqlCommandType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mapper 호출에서 난 DB 예외를 에러 코드가 있는 예외로 바꾼다 (api.md §1.2 공통 코드).
 *
 * <table>
 *   <caption>변환 규칙</caption>
 *   <tr><th>원인</th><th>결과</th></tr>
 *   <tr><td>유니크 제약 위반 (SQLState 23505)</td><td>{@code DUPLICATED} (409)</td></tr>
 *   <tr><td>FK 제약 위반 (23503), delete</td><td>{@code DATA_IN_USE} (409): 다른 데이터가 참조 중</td></tr>
 *   <tr><td>FK 제약 위반 (23503), insert·update</td><td>{@code SYSTEM_ERROR} (500): 부모 데이터 확인을 빠뜨린 버그</td></tr>
 *   <tr><td>원인 중에 {@link FrmkException}이 있음</td><td>그 예외 그대로 (MyBatis가 감싼 것을 벗긴다)</td></tr>
 *   <tr><td>그 외</td><td>바꾸지 않는다</td></tr>
 * </table>
 *
 * <p>SQLState는 PostgreSQL 기준이다. 원인 예외는 새 예외의 cause로 남는다.
 */
final class DbExceptionTranslator {

    static final String UNIQUE_VIOLATION = "23505";
    static final String FOREIGN_KEY_VIOLATION = "23503";

    /** DB 오류에서는 어떤 값이 중복인지 사용자에게 보여 줄 말을 만들 수 없다. 제약 이름은 로그에만 남긴다 */
    static final String DUPLICATED_TARGET = "데이터";

    /** 원인 예외가 자기 자신을 가리키는 등 끝나지 않는 체인을 막는다 */
    private static final int MAX_CAUSE_DEPTH = 20;

    private static final Logger log = LoggerFactory.getLogger(DbExceptionTranslator.class);

    private DbExceptionTranslator() {}

    /**
     * @param commandType 실행한 SQL 종류. FK 위반일 때만 찾는다
     */
    static RuntimeException translate(RuntimeException ex, Supplier<SqlCommandType> commandType) {
        FrmkException frmk = find(ex, FrmkException.class);
        if (frmk != null) {
            return frmk;
        }
        SQLException sql = sqlExceptionWithState(ex);
        if (sql == null) {
            return ex;
        }
        if (UNIQUE_VIOLATION.equals(sql.getSQLState())) {
            log.info("[{}] {}", BaseErrorCode.DUPLICATED.code(), firstLine(sql));
            return new BusinessException(BaseErrorCode.DUPLICATED, ex, DUPLICATED_TARGET);
        }
        if (FOREIGN_KEY_VIOLATION.equals(sql.getSQLState())) {
            if (commandType.get() == SqlCommandType.DELETE) {
                log.info("[{}] {}", BaseErrorCode.DATA_IN_USE.code(), firstLine(sql));
                return new BusinessException(BaseErrorCode.DATA_IN_USE, ex);
            }
            return new SystemException(ex);
        }
        return ex;
    }

    private static <E extends Throwable> E find(Throwable ex, Class<E> type) {
        Throwable current = ex;
        for (int depth = 0; current != null && depth < MAX_CAUSE_DEPTH; depth++) {
            if (type.isInstance(current)) {
                return type.cast(current);
            }
            current = current.getCause();
        }
        return null;
    }

    /** 일괄 실행(BatchUpdateException)은 SQLState를 다음 예외(nextException)에 담기도 한다 */
    private static SQLException sqlExceptionWithState(Throwable ex) {
        Throwable current = ex;
        for (int depth = 0; current != null && depth < MAX_CAUSE_DEPTH; depth++) {
            if (current instanceof SQLException sql) {
                for (SQLException next = sql; next != null; next = next.getNextException()) {
                    if (next.getSQLState() != null) {
                        return next;
                    }
                }
            }
            current = current.getCause();
        }
        return null;
    }

    /** PostgreSQL 메시지의 첫 줄에는 제약 이름만 있다. 다음 줄(Detail)에는 중복된 값이 있어 개인정보가 로그에 남을 수 있다 */
    private static String firstLine(SQLException ex) {
        String message = String.valueOf(ex.getMessage());
        int end = message.indexOf('\n');
        return end < 0 ? message : message.substring(0, end);
    }
}
