package com.insuranceerp.frmk.data.paging;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * 페이징 조회의 {@code sortBy}를 허용한 컬럼만으로 된 ORDER BY 절로 바꾼다 (api.md §3).
 *
 * <p>{@code sortBy}는 클라이언트 입력이다. XML에 {@code ${sortBy}}로 넣으면 SQL injection이 된다. 이 클래스가 만든 값만 {@code
 * ${orderBy}}로 넣는다.
 *
 * <pre>{@code
 * private static final SortColumns SORT = SortColumns.of(
 *         Map.of("aplyYymm", "aply_yymm", "agentId", "agnt_id", "alwnSqno", "alwn_sqno"),
 *         "-aplyYymm,alwnSqno");
 *
 * String orderBy = SORT.toOrderBy(req.getSortBy()); // "-aplyYymm,agentId" → "aply_yymm DESC, agnt_id ASC"
 * mapper.selectPage(req, orderBy); // BaseSearchMapper
 * }</pre>
 *
 * <p>{@code sortBy} 형식: 필드 이름을 쉼표로 나열한다. 앞에 {@code -}를 붙이면 내림차순이다. 비어 있으면 기본 정렬을 쓴다. 허용하지 않은
 * 필드면 {@code INVALID_INPUT}(400).
 */
public final class SortColumns {

    /** 컬럼 이름. 조인용 테이블 별칭(a.agnt_id)까지 허용한다 */
    private static final Pattern COLUMN = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)?");

    private static final String DESC_PREFIX = "-";

    private final Map<String, String> columns;
    private final String defaultOrderBy;

    private SortColumns(Map<String, String> columns, String defaultSortBy) {
        columns.forEach((field, column) -> {
            if (field.isBlank() || !COLUMN.matcher(column).matches()) {
                throw new IllegalArgumentException("정렬 필드·컬럼 이름이 올바르지 않습니다: " + field + "=" + column);
            }
        });
        this.columns = Map.copyOf(columns);
        if (defaultSortBy == null || defaultSortBy.isBlank()) {
            throw new IllegalArgumentException("기본 정렬이 없습니다. 페이지마다 순서가 달라지지 않게 기본 정렬을 정합니다");
        }
        this.defaultOrderBy =
                parse(defaultSortBy, () -> new IllegalArgumentException("기본 정렬에 허용하지 않은 필드가 있습니다: " + defaultSortBy));
    }

    /**
     * @param columns 정렬을 허용할 필드 이름(요청 값) → 컬럼 이름(SQL)
     * @param defaultSortBy {@code sortBy}가 비어 있을 때 쓸 정렬. {@code sortBy}와 같은 형식이고, 허용한 필드만 쓴다
     */
    public static SortColumns of(Map<String, String> columns, String defaultSortBy) {
        return new SortColumns(columns, defaultSortBy);
    }

    /** ORDER BY 뒤에 넣을 절. 예: {@code "aply_yymm DESC, agnt_id ASC"} */
    public String toOrderBy(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return defaultOrderBy;
        }
        return parse(sortBy, () -> new BusinessException(BaseErrorCode.INVALID_INPUT));
    }

    private String parse(String sortBy, Supplier<RuntimeException> invalid) {
        List<String> orders = new ArrayList<>();
        for (String item : sortBy.split(",")) {
            String field = item.trim();
            if (field.isEmpty()) {
                continue;
            }
            boolean desc = field.startsWith(DESC_PREFIX);
            String column = columns.get(desc ? field.substring(DESC_PREFIX.length()) : field);
            if (column == null) {
                throw invalid.get();
            }
            orders.add(column + (desc ? " DESC" : " ASC"));
        }
        if (orders.isEmpty()) {
            throw invalid.get();
        }
        return String.join(", ", orders);
    }
}
