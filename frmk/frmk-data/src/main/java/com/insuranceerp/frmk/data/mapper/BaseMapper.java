package com.insuranceerp.frmk.data.mapper;

import com.insuranceerp.frmk.core.entity.BaseEntity;
import java.util.List;

/**
 * {@code [Entity]Mapper}의 부모. 기본 CRUD 메서드 이름을 고정한다 (code.md §3.1).
 *
 * <pre>{@code
 * @Mapper
 * public interface AllowanceMapper extends BaseMapper<Allowance> {}
 * }</pre>
 *
 * <p>검색 조건으로 여러 건을 조회하는 메서드는 {@link BaseSearchMapper}에 있다.
 *
 * <p>frmk는 SQL을 만들지 않는다. SQL은 Mapper 인터페이스와 같은 경로의 {@code [Entity]Mapper.xml}에 쓰고, statement id는 메서드
 * 이름과 같다. SQL이 코드에 그대로 보여야 검토하고 튜닝할 수 있기 때문이다.
 *
 * <p>키는 엔티티 객체로 받는다. 키 필드만 채워 넘긴다. 키가 여러 컬럼인 테이블도 같은 메서드를 쓴다.
 *
 * <p>insert·update의 감사 컬럼은 frmk가 채운다. SQL에는 {@code #{frstCretUserId}} 등을 그대로 쓴다.
 *
 * <p>다건 메서드({@code insertList} 등)는 단건 메서드를 한 건씩 부르므로 XML이 필요 없다. 화면에서 하는 다건 처리(수백 건 이하)용이다.
 * 한 문장 SQL이 필요하면 Mapper에 같은 메서드를 다시 선언하고 XML에 SQL을 쓴다. 다시 선언하지 않으면 MyBatis는 XML보다 default 메서드를
 * 먼저 실행한다. 수만 건 단위 대량 처리는 Mapper가 아니라 frmk-batch로 한다.
 *
 * @param <T> 엔티티 클래스
 */
public interface BaseMapper<T extends BaseEntity> {

    /** 한 건 등록. 등록한 건수를 돌려준다. */
    int insert(T entity);

    /** 한 건 수정. 수정한 건수를 돌려준다. 0이면 대상이 없다. */
    int update(T entity);

    /** 한 건 삭제. 삭제한 건수를 돌려준다. 다른 데이터가 참조하고 있으면 {@code DATA_IN_USE}. */
    int delete(T key);

    /** 키로 한 건 조회. 없으면 {@code null}. */
    T selectOne(T key);

    /** 여러 건 등록. 등록한 건수의 합을 돌려준다. */
    default int insertList(List<T> entities) {
        int count = 0;
        for (T entity : entities) {
            count += insert(entity);
        }
        return count;
    }

    /** 여러 건 수정. 수정한 건수의 합을 돌려준다. 목록 크기보다 작으면 대상이 없는 건이 있다. */
    default int updateList(List<T> entities) {
        int count = 0;
        for (T entity : entities) {
            count += update(entity);
        }
        return count;
    }

    /** 여러 건 삭제. 삭제한 건수의 합을 돌려준다. 하나라도 참조 중이면 {@code DATA_IN_USE}. */
    default int deleteList(List<T> keys) {
        int count = 0;
        for (T key : keys) {
            count += delete(key);
        }
        return count;
    }
}
