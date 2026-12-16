package com.insuranceerp.frmk.core.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PagingTest {

    static class SampleReq extends BasePageReq {}

    @Test
    void 기본값은_1페이지_20건이다() {
        SampleReq req = new SampleReq();

        assertThat(req.getPage()).isEqualTo(1);
        assertThat(req.getPageSize()).isEqualTo(BasePageReq.DEFAULT_PAGE_SIZE);
        assertThat(req.getOffset()).isZero();
    }

    @Test
    void offset은_앞_페이지들의_건수다() {
        SampleReq req = new SampleReq();
        req.setPage(3);
        req.setPageSize(50);

        assertThat(req.getOffset()).isEqualTo(100);
    }

    @Test
    void 큰_페이지_번호에서도_offset이_넘치지_않는다() {
        SampleReq req = new SampleReq();
        req.setPage(Integer.MAX_VALUE);
        req.setPageSize(BasePageReq.MAX_PAGE_SIZE);

        assertThat(req.getOffset()).isEqualTo((long) (Integer.MAX_VALUE - 1) * BasePageReq.MAX_PAGE_SIZE);
    }

    @Test
    void 응답은_요청의_페이지_정보를_담는다() {
        SampleReq req = new SampleReq();
        req.setPage(2);
        req.setPageSize(10);

        BasePageResponse<String> res = BasePageResponse.of(List.of("a", "b"), req, 12);

        assertThat(res.content()).containsExactly("a", "b");
        assertThat(res.page()).isEqualTo(2);
        assertThat(res.pageSize()).isEqualTo(10);
        assertThat(res.totalCount()).isEqualTo(12);
    }

    @Test
    void 응답의_content는_원본을_바꿔도_그대로고_수정할_수_없다() {
        List<String> source = new ArrayList<>(List.of("a"));
        BasePageResponse<String> res = new BasePageResponse<>(source, 1, 20, 1);
        source.add("b");

        assertThat(res.content()).containsExactly("a");
        assertThatThrownBy(() -> res.content().add("c")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void content가_null이면_실패한다() {
        assertThatThrownBy(() -> new BasePageResponse<String>(null, 1, 20, 0)).isInstanceOf(NullPointerException.class);
    }
}
