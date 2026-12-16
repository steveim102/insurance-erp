package com.insuranceerp.frmk.core.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 페이징 조회 요청의 부모 (code.md §3.1, api.md §1.1).
 *
 * <p>{@code page}는 1부터 시작한다. 화면의 페이지 번호를 그대로 받는다.
 *
 * <p>{@code sortBy}는 클라이언트 입력이다. SQL의 ORDER BY에 그대로 넣지 말고, Mapper에서 허용한 컬럼만 쓴다.
 */
public abstract class BasePageReq extends BaseReq {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 1000;

    @Min(1)
    private int page = 1;

    @Min(1)
    @Max(MAX_PAGE_SIZE)
    private int pageSize = DEFAULT_PAGE_SIZE;

    private String sortBy;

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    /** SQL OFFSET 값. 큰 페이지 번호에서 int 범위를 넘지 않게 long으로 계산한다. */
    public long getOffset() {
        return (long) (page - 1) * pageSize;
    }
}
