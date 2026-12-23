package com.insuranceerp.frmk.data;

import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.type.JdbcType;
import org.mybatis.spring.boot.autoconfigure.ConfigurationCustomizer;

/**
 * 모든 서비스가 같게 쓰는 MyBatis 설정.
 *
 * <ul>
 *   <li>{@code mapUnderscoreToCamelCase}: 컬럼 {@code frst_cret_user_id} → 필드 {@code frstCretUserId}. 컬럼 이름 규칙(db.md
 *       §2)과 엔티티 필드를 1:1로 맞추므로 항상 켠다
 *   <li>{@code jdbcTypeForNull=NULL}: 타입을 적지 않은 {@code null} 파라미터를 PostgreSQL 드라이버가 받도록 한다
 *   <li>기본 statement timeout {@value #DEFAULT_STATEMENT_TIMEOUT_SECONDS}초: 느린 쿼리 하나가 커넥션을 오래 잡지 않게 한다.
 *       배치처럼 더 길어야 하면 {@code mybatis.configuration.default-statement-timeout}으로 바꾼다
 * </ul>
 */
public class MybatisDefaults implements ConfigurationCustomizer {

    public static final int DEFAULT_STATEMENT_TIMEOUT_SECONDS = 30;

    @Override
    public void customize(Configuration configuration) {
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setJdbcTypeForNull(JdbcType.NULL);
        if (configuration.getDefaultStatementTimeout() == null) {
            configuration.setDefaultStatementTimeout(DEFAULT_STATEMENT_TIMEOUT_SECONDS);
        }
    }
}
