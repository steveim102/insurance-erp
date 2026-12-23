package com.insuranceerp.frmk.data.paging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SortColumnsTest {

    static final SortColumns SORT = SortColumns.of(
            Map.of("aplyYymm", "aply_yymm", "agentId", "a.agnt_id", "alwnSqno", "alwn_sqno"), "-aplyYymm,alwnSqno");

    @Test
    void 필드를_컬럼으로_바꾸고_마이너스는_내림차순이다() {
        assertThat(SORT.toOrderBy("-aplyYymm,agentId")).isEqualTo("aply_yymm DESC, a.agnt_id ASC");
    }

    @Test
    void 공백과_빈_항목은_무시한다() {
        assertThat(SORT.toOrderBy(" agentId , ,-alwnSqno ")).isEqualTo("a.agnt_id ASC, alwn_sqno DESC");
    }

    @Test
    void 비어_있으면_기본_정렬이다() {
        assertThat(SORT.toOrderBy(null)).isEqualTo("aply_yymm DESC, alwn_sqno ASC");
        assertThat(SORT.toOrderBy("  ")).isEqualTo("aply_yymm DESC, alwn_sqno ASC");
    }

    @ParameterizedTest
    @ValueSource(strings = {"agnt_id", "agentId;drop table t_allowance", "agentId desc", "--agentId", ",", "AGENTID"})
    void 허용하지_않은_값은_INVALID_INPUT이다(String sortBy) {
        assertThatThrownBy(() -> SORT.toOrderBy(sortBy))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.INVALID_INPUT));
    }

    @Test
    void 컬럼_이름이_올바르지_않으면_만들_수_없다() {
        assertThatThrownBy(() -> SortColumns.of(Map.of("agentId", "agnt_id; drop"), "agentId"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SortColumns.of(Map.of("agentId", "AGNT_ID"), "agentId"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 기본_정렬이_없거나_허용하지_않은_필드면_만들_수_없다() {
        assertThatThrownBy(() -> SortColumns.of(Map.of("agentId", "agnt_id"), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SortColumns.of(Map.of("agentId", "agnt_id"), "agentNm"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
