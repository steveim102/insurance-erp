package com.insuranceerp.frmk.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.insuranceerp.frmk.core.user.UserContextHolder;
import com.insuranceerp.frmk.core.user.UserHeaders;
import com.insuranceerp.frmk.web.testapp.TestApplication;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = TestApplication.class)
@AutoConfigureMockMvc
class FrmkWebTest {

    private static final String PROBLEM_JSON = "application/problem+json";

    @Autowired
    MockMvc mvc;

    @Nested
    class 예외_응답 {

        @Test
        void BusinessException은_에러_코드의_상태와_메시지로_응답한다() throws Exception {
            mvc.perform(get("/test/business"))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.title").value("Not Found"))
                    .andExpect(jsonPath("$.code").value("DATA_NOT_FOUND"))
                    .andExpect(jsonPath("$.detail").value("설계사 A0011을(를) 찾을 수 없습니다."))
                    .andExpect(jsonPath("$.instance").value("/test/business"))
                    .andExpect(jsonPath("$.traceId").value(matchesPattern("[0-9a-f]{32}")));
        }

        @Test
        void SystemException의_원인은_응답에_나가지_않는다() throws Exception {
            mvc.perform(get("/test/system"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.code").value("SYSTEM_ERROR"))
                    .andExpect(jsonPath("$.detail").value("시스템 오류가 발생했습니다."))
                    .andExpect(content().string(not(containsString("secret"))));
        }

        @Test
        void 처리하지_않은_예외는_SYSTEM_ERROR다() throws Exception {
            mvc.perform(get("/test/unexpected"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.code").value("SYSTEM_ERROR"))
                    .andExpect(content().string(not(containsString("boom"))));
        }

        @Test
        void 없는_URL은_API_NOT_FOUND다() throws Exception {
            mvc.perform(get("/test/none"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("API_NOT_FOUND"));
        }

        @Test
        void 지원하지_않는_메서드는_METHOD_NOT_ALLOWED다() throws Exception {
            mvc.perform(delete("/test/business"))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                    .andExpect(header().string("Allow", containsString("GET")));
        }

        @Test
        void 지원하지_않는_Content_Type은_UNSUPPORTED_MEDIA_TYPE이다() throws Exception {
            mvc.perform(post("/test/add").contentType(MediaType.TEXT_PLAIN).content("x"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        }

        @Test
        void 업로드_크기_초과는_PAYLOAD_TOO_LARGE다() throws Exception {
            mvc.perform(get("/test/too-large"))
                    .andExpect(status().isPayloadTooLarge())
                    .andExpect(jsonPath("$.code").value("PAYLOAD_TOO_LARGE"));
        }

        @Test
        void 들어온_traceparent의_traceId를_응답에_담는다() throws Exception {
            mvc.perform(get("/test/business")
                            .header("traceparent", "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"))
                    .andExpect(jsonPath("$.traceId").value("4bf92f3577b34da6a3ce929d0e0e4736"));
        }

        @Test
        @ExtendWith(OutputCaptureExtension.class)
        void 서버_오류는_traceId와_함께_ERROR_로그를_남긴다(CapturedOutput output) throws Exception {
            mvc.perform(get("/test/system")
                    .header("traceparent", "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01"));

            assertThat(output)
                    .contains("ERROR")
                    .contains("[SYSTEM_ERROR]")
                    .contains("0af7651916cd43dd8448eb211c80319c")
                    .contains("db password=secret");
        }
    }

    @Nested
    class 입력값_검증 {

        @Test
        void 본문_검증_실패는_필드별_사유를_한국어로_준다() throws Exception {
            mvc.perform(post("/test/add")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":\"100\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.detail").value("입력값이 올바르지 않습니다."))
                    .andExpect(jsonPath("$.errors[0].field").value("name"))
                    .andExpect(jsonPath("$.errors[0].reason").value("공백일 수 없습니다"));
        }

        @Test
        void 쿼리_검증_실패도_필드별_사유를_준다() throws Exception {
            mvc.perform(get("/test/page").param("page", "0"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.errors[*].field").value(hasItem("page")));
        }

        @Test
        void 파라미터_검증_실패도_필드별_사유를_준다() throws Exception {
            mvc.perform(get("/test/param").param("size", "0"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.errors[0].field").value("size"));
        }

        @Test
        void 깨진_JSON은_INVALID_INPUT이다() throws Exception {
            mvc.perform(post("/test/add")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
    }

    @Nested
    class 사용자_컨텍스트 {

        @Test
        void 사용자_헤더가_없으면_UNAUTHORIZED다() throws Exception {
            mvc.perform(get("/test/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        @Test
        void 사용자_헤더에서_ID와_역할을_읽는다() throws Exception {
            mvc.perform(get("/test/me")
                            .header(UserHeaders.USER_ID, "A0011")
                            .header(UserHeaders.USER_ROLES, "AGENT, MANAGER"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value("A0011"))
                    .andExpect(jsonPath("$.roles").value(containsInAnyOrder("AGENT", "MANAGER")));
        }

        @Test
        void 역할이_없으면_ACCESS_DENIED다() throws Exception {
            mvc.perform(get("/test/manager")
                            .header(UserHeaders.USER_ID, "A0011")
                            .header(UserHeaders.USER_ROLES, "AGENT"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        }

        @Test
        void 요청이_끝나면_사용자를_지운다() throws Exception {
            mvc.perform(get("/test/me").header(UserHeaders.USER_ID, "A0011"));

            assertThat(UserContextHolder.get()).isEmpty();
        }
    }

    @Nested
    class requestUserId_덮어쓰기 {

        @Test
        void 본문의_requestUserId는_현재_사용자로_바뀐다() throws Exception {
            mvc.perform(post("/test/add")
                            .header(UserHeaders.USER_ID, "A0011")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"n\",\"amount\":\"1\",\"requestUserId\":\"hacker\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requestUserId").value("A0011"));
        }

        @Test
        void 사용자가_없으면_본문_값을_지운다() throws Exception {
            mvc.perform(post("/test/add")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"n\",\"amount\":\"1\",\"requestUserId\":\"hacker\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requestUserId").value(nullValue()));
        }

        @Test
        void 쿼리의_requestUserId도_현재_사용자로_바뀐다() throws Exception {
            mvc.perform(get("/test/page").header(UserHeaders.USER_ID, "A0011").param("requestUserId", "hacker"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requestUserId").value("A0011"));
        }

        @Test
        void 목록_요청은_요소마다_바뀐다() throws Exception {
            mvc.perform(
                            post("/test/adds")
                                    .header(UserHeaders.USER_ID, "A0011")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(
                                            "[{\"name\":\"a\",\"amount\":\"1\",\"requestUserId\":\"x\"},{\"name\":\"b\",\"amount\":\"2\"}]"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0]").value("A0011"))
                    .andExpect(jsonPath("$[1]").value("A0011"));
        }
    }

    @Nested
    class 금액_JSON {

        @Test
        void BigDecimal은_지수_표기_없는_문자열로_나간다() throws Exception {
            mvc.perform(get("/test/money"))
                    .andExpect(jsonPath("$.amount").value("1250000.10"))
                    .andExpect(jsonPath("$.exponent").value("1000"));
        }

        @Test
        void 요청은_문자열과_숫자를_모두_받는다() throws Exception {
            mvc.perform(post("/test/add")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"n\",\"amount\":\"123.450\"}"))
                    .andExpect(jsonPath("$.amount").value("123.450"));
            mvc.perform(post("/test/add")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"n\",\"amount\":123.450}"))
                    .andExpect(jsonPath("$.amount").value("123.450"));
        }
    }
}
