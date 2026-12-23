package com.insuranceerp.frmk.data.audit;

import com.insuranceerp.frmk.core.entity.BaseEntity;
import com.insuranceerp.frmk.core.error.SystemException;
import com.insuranceerp.frmk.core.user.UserContext;
import com.insuranceerp.frmk.core.user.UserContextHolder;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;

/**
 * insert·update 직전에 {@link BaseEntity}의 감사 필드를 채운다 (db.md §3 규칙 1).
 *
 * <ul>
 *   <li>insert: 생성자·생성 일시·변경자·변경 일시 4개
 *   <li>update: 변경자·변경 일시 2개
 * </ul>
 *
 * <p>사용자는 {@link UserContextHolder}에서, 시각은 {@link Clock}에서 가져온다. 이미 들어 있는 값도 덮어쓴다. 서비스가 넣은 값을 믿지
 * 않아야 감사 컬럼을 위조할 수 없다.
 *
 * <p>파라미터가 엔티티 하나든, 목록(다건 등록)이든, {@code @Param}으로 묶인 Map이든 그 안의 {@link BaseEntity}를 모두 찾는다.
 * {@code BaseEntity}가 아닌 파라미터(키와 값만 넘기는 update 등)는 채우지 못하므로, update는 엔티티 객체로 넘긴다.
 *
 * <p>사용자가 없으면 실패한다. 누가 바꿨는지 모르는 데이터를 남기지 않기 위해서다. 배치·이벤트 수신은 frmk가 시스템 사용자를 넣는다.
 */
@Intercepts(
        @Signature(
                type = Executor.class,
                method = "update",
                args = {MappedStatement.class, Object.class}))
public class AuditInterceptor implements Interceptor {

    /** Map → 목록 → 엔티티까지 찾는다. 더 깊은 구조는 MyBatis 파라미터로 쓰지 않는다 */
    private static final int MAX_DEPTH = 2;

    private final Clock clock;

    public AuditInterceptor(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
        SqlCommandType type = statement.getSqlCommandType();
        if (type == SqlCommandType.INSERT || type == SqlCommandType.UPDATE) {
            Set<BaseEntity> entities = Collections.newSetFromMap(new IdentityHashMap<>());
            collect(invocation.getArgs()[1], 0, entities);
            if (!entities.isEmpty()) {
                fill(entities, type, currentUserId(statement), LocalDateTime.now(clock));
            }
        }
        return invocation.proceed();
    }

    private static void collect(Object parameter, int depth, Set<BaseEntity> entities) {
        if (parameter instanceof BaseEntity entity) {
            entities.add(entity);
            return;
        }
        if (depth >= MAX_DEPTH) {
            return;
        }
        if (parameter instanceof Map<?, ?> map) {
            map.values().forEach(value -> collect(value, depth + 1, entities));
        } else if (parameter instanceof Iterable<?> items) {
            items.forEach(item -> collect(item, depth + 1, entities));
        } else if (parameter instanceof Object[] items) {
            for (Object item : items) {
                collect(item, depth + 1, entities);
            }
        }
    }

    private static void fill(Set<BaseEntity> entities, SqlCommandType type, String userId, LocalDateTime now) {
        for (BaseEntity entity : entities) {
            if (type == SqlCommandType.INSERT) {
                entity.setFrstCretUserId(userId);
                entity.setFrstCretDtm(now);
            }
            entity.setLastChngUserId(userId);
            entity.setLastChngDtm(now);
        }
    }

    private static String currentUserId(MappedStatement statement) {
        return UserContextHolder.get()
                .map(UserContext::userId)
                .orElseThrow(() -> new SystemException(new IllegalStateException("감사 컬럼을 채울 사용자가 없습니다. statement="
                        + statement.getId()
                        + ". HTTP 요청 밖(배치·이벤트·비동기)에서는 frmk가 UserContextHolder에 시스템 사용자를 넣어야 합니다.")));
    }
}
