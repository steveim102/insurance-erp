package com.insuranceerp.frmk.data.mapper;

import com.insuranceerp.frmk.core.dto.BasePageReq;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 검색 조건으로 여러 건을 조회하는 Mapper의 부모. 목록·페이징 조회 메서드 이름과 파라미터 이름을 고정한다 (code.md §3.1).
 *
 * <pre>{@code
 * @Mapper
 * public interface AllowanceMapper extends BaseMapper<Allowance>, BaseSearchMapper<AllowanceReq, AllowanceRes> {}
 * }</pre>
 *
 * <p>{@link BaseMapper}와 따로 둔다. 조회 결과는 조인한 {@code [Entity]Res}일 때가 많아 엔티티 타입에 묶지 않고, 검색 화면이 없는 Mapper는
 * 상속하지 않아도 된다.
 *
 * <p>XML에서 검색 조건은 {@code #{req.필드}}, 정렬은 {@code ORDER BY ${orderBy}}, 페이지는 {@code LIMIT #{req.pageSize} OFFSET
 * #{req.offset}}로 쓴다. {@code orderBy}에는 {@link com.insuranceerp.frmk.data.paging.SortColumns}가 만든 값만 넘긴다.
 *
 * <p>MyBatis는 statement id가 메서드 이름이라 같은 이름의 메서드를 오버로딩할 수 없다. 이 인터페이스의 메서드 이름을 다른 파라미터로 다시
 * 선언하지 않는다.
 *
 * @param <R> 검색 조건 ({@code [Entity]Req})
 * @param <S> 조회 결과 한 건. 엔티티 또는 {@code [Entity]Res}
 */
public interface BaseSearchMapper<R extends BasePageReq, S> {

    /** 조건에 맞는 전부를 조회한다. page·pageSize는 쓰지 않는다. 엑셀 내려받기처럼 전체가 필요할 때만 쓴다. */
    List<S> selectList(@Param("req") R req, @Param("orderBy") String orderBy);

    /** 조건에 맞는 한 페이지를 조회한다. */
    List<S> selectPage(@Param("req") R req, @Param("orderBy") String orderBy);

    /** 조건에 맞는 전체 건수. {@code selectPage}와 같은 조건을 쓴다. */
    long selectCount(@Param("req") R req);
}
