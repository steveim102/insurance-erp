package com.insuranceerp.frmk.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.insuranceerp.frmk.core.dto.BasePageResponse;
import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import com.insuranceerp.frmk.core.error.SystemException;
import com.insuranceerp.frmk.core.user.UserContext;
import com.insuranceerp.frmk.core.user.UserContextHolder;
import com.insuranceerp.frmk.data.paging.SortColumns;
import com.insuranceerp.frmk.data.testapp.SampleAgent;
import com.insuranceerp.frmk.data.testapp.SampleAgentMapper;
import com.insuranceerp.frmk.data.testapp.SampleContract;
import com.insuranceerp.frmk.data.testapp.SampleContractMapper;
import com.insuranceerp.frmk.data.testapp.SampleContractReq;
import com.insuranceerp.frmk.data.testapp.SampleContractRes;
import com.insuranceerp.frmk.data.testapp.TestApplication;
import com.insuranceerp.frmk.data.testapp.TestClock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.JdbcType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = TestApplication.class)
@Transactional
class FrmkDataTest {

    static final LocalDateTime T1 = LocalDateTime.of(2026, 12, 17, 10, 30, 0);
    static final LocalDateTime T2 = LocalDateTime.of(2026, 12, 18, 9, 0, 0);

    @Autowired
    SampleAgentMapper agentMapper;

    @Autowired
    SampleContractMapper contractMapper;

    @Autowired
    TestClock clock;

    @BeforeEach
    void setUp() {
        login("U0001");
        clock.set(T1);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    static void login(String userId) {
        UserContextHolder.set(new UserContext(userId, Set.of()));
    }

    @Nested
    class 감사_컬럼 {

        @Test
        void insert는_4개를_모두_채우고_넣어_둔_값은_덮어쓴다() {
            SampleAgent agent = new SampleAgent("A1001", "홍길동");
            agent.setFrstCretUserId("HACKER");

            agentMapper.insert(agent);

            SampleAgent saved = agentMapper.selectOne(new SampleAgent("A1001", null));
            assertThat(saved.getFrstCretUserId()).isEqualTo("U0001");
            assertThat(saved.getFrstCretDtm()).isEqualTo(T1);
            assertThat(saved.getLastChngUserId()).isEqualTo("U0001");
            assertThat(saved.getLastChngDtm()).isEqualTo(T1);
        }

        @Test
        void update는_변경자와_변경_일시만_바꾼다() {
            agentMapper.insert(new SampleAgent("A1002", "홍길동"));
            login("U0002");
            clock.set(T2);

            agentMapper.update(new SampleAgent("A1002", "김철수"));

            SampleAgent saved = agentMapper.selectOne(new SampleAgent("A1002", null));
            assertThat(saved.getAgntNm()).isEqualTo("김철수");
            assertThat(saved.getFrstCretUserId()).isEqualTo("U0001");
            assertThat(saved.getFrstCretDtm()).isEqualTo(T1);
            assertThat(saved.getLastChngUserId()).isEqualTo("U0002");
            assertThat(saved.getLastChngDtm()).isEqualTo(T2);
        }

        @Test
        void 다건_default_메서드는_단건을_한_건씩_부르고_감사_컬럼을_채운다() {
            agentMapper.insert(new SampleAgent("A1007", "홍길동"));
            List<SampleContract> contracts =
                    List.of(new SampleContract("C1007", "A1007"), new SampleContract("C1008", "A1007"));

            assertThat(contractMapper.insertList(contracts)).isEqualTo(2);
            login("U0002");
            clock.set(T2);
            assertThat(contractMapper.updateList(contracts)).isEqualTo(2);

            SampleContract saved = contractMapper.selectOne(new SampleContract("C1008", null));
            assertThat(saved.getFrstCretUserId()).isEqualTo("U0001");
            assertThat(saved.getLastChngUserId()).isEqualTo("U0002");
            assertThat(saved.getLastChngDtm()).isEqualTo(T2);

            assertThat(contractMapper.deleteList(contracts)).isEqualTo(2);
            assertThat(contractMapper.selectOne(new SampleContract("C1007", null)))
                    .isNull();
        }

        @Test
        void 목록으로_넘긴_엔티티도_모두_채운다() {
            agentMapper.insertList(List.of(new SampleAgent("A1003", "가"), new SampleAgent("A1004", "나")));

            assertThat(agentMapper.selectOne(new SampleAgent("A1003", null)).getFrstCretUserId())
                    .isEqualTo("U0001");
            assertThat(agentMapper.selectOne(new SampleAgent("A1004", null)).getFrstCretUserId())
                    .isEqualTo("U0001");
        }

        @Test
        void Param으로_묶은_엔티티도_채운다() {
            agentMapper.insert(new SampleAgent("A1005", "홍길동"));
            login("U0002");

            agentMapper.updateName(new SampleAgent("A1005", "김철수"), "개명");

            assertThat(agentMapper.selectOne(new SampleAgent("A1005", null)).getLastChngUserId())
                    .isEqualTo("U0002");
        }

        @Test
        void 사용자가_없으면_SYSTEM_ERROR로_실패한다() {
            UserContextHolder.clear();

            assertThatThrownBy(() -> agentMapper.insert(new SampleAgent("A1006", "홍길동")))
                    .isInstanceOfSatisfying(SystemException.class, e -> {
                        assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.SYSTEM_ERROR);
                        assertThat(e.getCause())
                                .isInstanceOf(IllegalStateException.class)
                                .hasMessageContaining("SampleAgentMapper.insert");
                    });
        }
    }

    @Nested
    class DB_예외_변환 {

        @Test
        void 유니크_제약_위반은_DUPLICATED다() {
            agentMapper.insert(new SampleAgent("A2001", "홍길동"));

            assertThatThrownBy(() -> agentMapper.insert(new SampleAgent("A2001", "김철수")))
                    .isInstanceOfSatisfying(BusinessException.class, e -> {
                        assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.DUPLICATED);
                        assertThat(e.getMessage()).isEqualTo("데이터이(가) 이미 등록되어 있습니다.");
                    });
        }

        @Test
        void 참조_중인_데이터_삭제는_DATA_IN_USE다() {
            agentMapper.insert(new SampleAgent("A2002", "홍길동"));
            contractMapper.insert(new SampleContract("C2002", "A2002"));

            assertThatThrownBy(() -> agentMapper.delete(new SampleAgent("A2002", null)))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.DATA_IN_USE));
        }

        @Test
        void 다건_삭제의_참조_위반도_DATA_IN_USE다() {
            agentMapper.insert(new SampleAgent("A2004", "홍길동"));
            agentMapper.insert(new SampleAgent("A2005", "김철수"));
            contractMapper.insert(new SampleContract("C2005", "A2005"));

            assertThatThrownBy(() -> agentMapper.deleteList(
                            List.of(new SampleAgent("A2004", null), new SampleAgent("A2005", null))))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.DATA_IN_USE));
        }

        @Test
        void 다건_등록의_유니크_위반도_DUPLICATED다() {
            agentMapper.insert(new SampleAgent("A2006", "홍길동"));

            assertThatThrownBy(() -> contractMapper.insertList(
                            List.of(new SampleContract("C2006", "A2006"), new SampleContract("C2006", "A2006"))))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.DUPLICATED));
        }

        @Test
        void 없는_부모를_참조하는_등록은_SYSTEM_ERROR다() {
            assertThatThrownBy(() -> contractMapper.insert(new SampleContract("C2003", "NONE")))
                    .isInstanceOfSatisfying(
                            SystemException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.SYSTEM_ERROR));
        }

        @Test
        void 제약_위반이_아닌_DB_오류는_바꾸지_않는다() {
            assertThatThrownBy(() -> agentMapper.selectBroken()).isInstanceOf(DataAccessException.class);
        }
    }

    @Nested
    class MyBatis_설정 {

        @Autowired
        SqlSessionFactory sqlSessionFactory;

        @Test
        void 공통_설정이_적용된다() {
            Configuration configuration = sqlSessionFactory.getConfiguration();

            assertThat(configuration.isMapUnderscoreToCamelCase()).isTrue();
            assertThat(configuration.getJdbcTypeForNull()).isEqualTo(JdbcType.NULL);
            assertThat(configuration.getDefaultStatementTimeout())
                    .isEqualTo(MybatisDefaults.DEFAULT_STATEMENT_TIMEOUT_SECONDS);
        }
    }

    @Nested
    class 검색_조회 {

        final SortColumns sort = SortColumns.of(Map.of("cntrNo", "c.cntr_no", "agntNm", "a.agnt_nm"), "cntrNo");

        @BeforeEach
        void 계약_5건() {
            agentMapper.insertList(List.of(
                    new SampleAgent("S0001", "가나"), new SampleAgent("S0002", "가다"), new SampleAgent("S0003", "나라")));
            contractMapper.insertList(List.of(
                    new SampleContract("K0001", "S0002"),
                    new SampleContract("K0002", "S0001"),
                    new SampleContract("K0003", "S0002"),
                    new SampleContract("K0004", "S0001"),
                    new SampleContract("K0005", "S0003")));
        }

        static SampleContractReq req(String agntNm, int page, int pageSize) {
            SampleContractReq req = new SampleContractReq();
            req.setAgntNm(agntNm);
            req.setPage(page);
            req.setPageSize(pageSize);
            return req;
        }

        static List<String> cntrNos(List<SampleContractRes> rows) {
            return rows.stream().map(SampleContractRes::getCntrNo).toList();
        }

        @Test
        void selectPage는_조건과_정렬을_적용해_한_페이지를_돌려준다() {
            SampleContractReq req = req("가", 2, 2);

            List<SampleContractRes> rows = contractMapper.selectPage(req, sort.toOrderBy("agntNm,-cntrNo"));

            // 가나(K0004, K0002), 가다(K0003, K0001) 중 2페이지
            assertThat(cntrNos(rows)).containsExactly("K0003", "K0001");
            assertThat(rows.get(0).getAgntNm()).isEqualTo("가다");
            assertThat(rows.get(0).getAgntId()).isEqualTo("S0002");
        }

        @Test
        void selectCount는_페이지와_상관없이_조건에_맞는_전체_건수다() {
            assertThat(contractMapper.selectCount(req("가", 2, 2))).isEqualTo(4);
            assertThat(contractMapper.selectCount(req(null, 1, 20))).isEqualTo(5);
        }

        @Test
        void selectList는_페이지를_무시하고_조건에_맞는_전부를_돌려준다() {
            List<SampleContractRes> rows = contractMapper.selectList(req("가", 2, 2), sort.toOrderBy(null));

            assertThat(cntrNos(rows)).containsExactly("K0001", "K0002", "K0003", "K0004");
        }

        @Test
        void 페이지와_건수로_BasePageResponse를_만든다() {
            SampleContractReq req = req(null, 3, 2);

            BasePageResponse<SampleContractRes> page = BasePageResponse.of(
                    contractMapper.selectPage(req, sort.toOrderBy(req.getSortBy())),
                    req,
                    contractMapper.selectCount(req));

            assertThat(cntrNos(page.content())).containsExactly("K0005");
            assertThat(page.totalCount()).isEqualTo(5);
            assertThat(page.page()).isEqualTo(3);
        }
    }
}
