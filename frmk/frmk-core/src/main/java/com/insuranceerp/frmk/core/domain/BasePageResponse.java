package com.insuranceerp.frmk.core.domain;

import java.util.List;
import java.util.Objects;

/**
 * 페이징 조회 응답 {@code {content, page, pageSize, totalCount}} (api.md §1.1).
 *
 * @param content 현재 페이지의 데이터. 변경할 수 없는 목록으로 보관한다
 * @param page 현재 페이지 번호 (1부터)
 * @param pageSize 페이지 크기
 * @param totalCount 조건에 맞는 전체 건수
 */
public record BasePageResponse<T>(List<T> content, int page, int pageSize, long totalCount) {

    public BasePageResponse {
        Objects.requireNonNull(content, "content");
        content = List.copyOf(content);
    }

    /** 요청의 page·pageSize를 그대로 응답에 담는다. */
    public static <T> BasePageResponse<T> of(List<T> content, BasePageReq req, long totalCount) {
        return new BasePageResponse<>(content, req.getPage(), req.getPageSize(), totalCount);
    }
}
