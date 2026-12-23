# API 컨벤션 (API)

- 상태: 초안
- 일자: 2026-12-08
- 관련: `code.md`, `01-architecture/communication.md`

> 강제 수단: **build** / **hook** / **skill** / **CLAUDE.md** (`code.md` 참고)

## 1. 응답 형식: HTTP 상태 코드 + ProblemDetail

**결정: 성공과 실패를 HTTP 상태 코드로 구분하고, 에러 본문은 RFC 7807 Problem Details 형식으로 보낸다.**

- 이유: 서비스 간 호출에서 **상태 코드만 보고 성공과 실패를 판단**할 수 있다. gateway와 관측성 도구도 별도 설정 없이 에러율을 집계한다.
- 검토한 대안: 공통 래퍼(`200 {code, message, data}`). 실패해도 `200`이라 호출하는 서비스가 본문을 열어 봐야 실패를 안다. 네이버·카카오·토스·Google·SAP 같은 공개 API도 상태 코드 방식을 쓴다.
- 업무 에러 코드(`code`)는 유지한다. 상태 코드만으로는 "이미 마감됨"과 "지급 한도 초과"를 구분할 수 없다.

### 1.1 성공

| 요청 | 상태 | 본문 |
|---|---|---|
| GET 단건·목록 | `200` | 데이터 그대로 (래퍼 없음) |
| GET 페이징 | `200` | `BasePageResponse` — `{content, page, pageSize, totalCount}` |
| POST 등록 | `201` | 생성된 ID `{id}` |
| PATCH 수정 / DELETE 삭제 | `204` | 없음 |

### 1.2 실패

```json
HTTP/1.1 409 Conflict
Content-Type: application/problem+json

{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "2026-11월 수당은 이미 마감되었습니다.",
  "code": "COMM_ALREADY_CLOSED",
  "instance": "/commission/allowance/allowances/123",
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
  "errors": [ { "field": "...", "reason": "..." } ]
}
```

| 상태 | 언제 | 예 |
|---|---|---|
| `400` | 입력값 오류 (`@Valid` 실패) — `errors`에 필드별 사유 | 필수값 누락 |
| `401` / `403` | 인증 실패 / 권한 없음 (gateway·auth-service) | 토큰 만료 |
| `404` | 대상 없음 | 없는 설계사 ID |
| `409` | 업무 규칙 위반, 상태 충돌 | 마감된 월 수정 |
| `500` | 시스템 오류 (원인은 로그에만, 본문에 스택트레이스 금지) | |
| `503` | 의존 서비스·DB 장애 | |

| # | 규칙 | 강제 수단 |
|---|---|---|
| 1 | Controller는 응답을 공통 래퍼 클래스로 감싸지 않는다 | build (ArchUnit) |
| 2 | 에러는 예외로 던지고, 변환은 frmk의 공통 예외 처리기(`@RestControllerAdvice`)가 한다. Controller에서 try-catch로 응답을 만들지 않는다 | build (ArchUnit) + skill |
| 3 | 업무 에러 코드는 `{서비스 약어}_{enum 상수 이름}` (예: `COMM_ALREADY_CLOSED`, `ORG_AGENT_NOT_FOUND`). 서비스별 enum으로 정의하고 frmk의 `ErrorCode` 인터페이스를 구현한다 | skill + CLAUDE.md. 형식은 서비스가 작성한 `ErrorCodeVerifier` 테스트가 build에서 검사 |
| 4 | `traceId`를 항상 넣는다 (로그 추적용) | frmk 자동 |

**예외 체계 (frmk-core `com.insuranceerp.frmk.core.error`)**

**결정: HTTP 상태는 에러 코드가 정한다. `ErrorCode`가 코드·상태·메시지 템플릿을 함께 가지고, 예외는 `BusinessException`과 `SystemException` 두 가지만 던진다.**

```java
public enum CommErrorCode implements ErrorCode {
    ALREADY_CLOSED("COMM_ALREADY_CLOSED", 409, "{0} 수당은 이미 마감되었습니다.");
    ...
}

throw new BusinessException(CommErrorCode.ALREADY_CLOSED, "2026-11월");   // 409, detail = "2026-11월 수당은 ..."
throw new BusinessException(BaseErrorCode.DATA_NOT_FOUND, "설계사 A0011"); // 404, 공통 코드
throw new SystemException(BaseErrorCode.SERVICE_UNAVAILABLE, e);           // 503, 원인 e는 로그에만
```

| 예외 | 언제 | 상태 |
|---|---|---|
| `BusinessException` | 업무 규칙 위반, 대상 없음 등 예상할 수 있는 오류 | 주로 4xx |
| `SystemException` | 외부 시스템 장애, 예상하지 못한 상태. 원인만 주면 `SYSTEM_ERROR`(500) | 5xx |

- 이유: 던지는 방법이 한 가지라 skill·리뷰가 단순하다. 같은 코드가 호출 위치마다 다른 상태로 나가는 불일치가 생기지 않는다.
- 검토한 대안: 상태별 예외 클래스(`NotFoundException`, `ConflictException`). 던지는 쪽에서 상태가 보이지만, 같은 코드를 다른 예외로 던지면 상태가 달라진다. 코드 번호 대역으로 상태 매핑(예: `1xxx`=404)은 규칙을 외워야 하고 실수가 숨는다.
- 메시지는 enum에 한국어 템플릿(`MessageFormat`)으로 둔다. 코드와 문구가 한 줄에 있어 누락이 없다. 다국어는 지원하지 않는다. 작은따옴표는 `''`로 쓴다.
- frmk 공통 코드는 약어 없이 상수 이름 그대로다(`BaseErrorCode`). 서비스 코드는 항상 약어로 시작하므로 겹치지 않는다.
- 서비스는 단위 테스트에서 `ErrorCodeVerifier.verify(CommErrorCode.class, "COMM")`을 호출한다. 코드가 `{약어}_{상수 이름}`과 같은지, UPPER_SNAKE_CASE인지, 중복·상태 범위(400~599)·빈 메시지를 검사한다.

**공통 코드 (`BaseErrorCode`)**

**결정: 서비스가 직접 던지는 범용 코드는 `DATA_NOT_FOUND`·`DUPLICATED` 두 개로 고정한다. 나머지 공통 코드는 frmk가 Spring·DB 예외를 바꿀 때만 쓴다. 업무 규칙 오류는 서비스 코드로 만든다.**

| 코드 | 상태 | 누가 내나 | enum 추가 |
|---|---|---|---|
| `INVALID_INPUT` | 400 | web: `@Valid` 실패, 타입 오류, 깨진 JSON (`errors`에 필드별 사유) | 3-3 ✅ |
| `UNAUTHORIZED` | 401 | web: 사용자 헤더 없음 (`UserContextHolder.require()`) | 3-4 ✅ |
| `ACCESS_DENIED` | 403 | web: 역할 없음 (`UserContextHolder.requireRole()`) | 3-4 ✅ |
| `API_NOT_FOUND` | 404 | web: 없는 URL | 3-4 ✅ |
| `DATA_NOT_FOUND` | 404 | **서비스**: 대상 데이터 없음. 인자로 대상을 준다 (`"설계사 A0011"`) | 3-3 ✅ |
| `METHOD_NOT_ALLOWED` | 405 | web: 지원하지 않는 HTTP 메서드 | 3-4 ✅ |
| `DUPLICATED` | 409 | **서비스**: 등록 전 중복 확인. data: DB 유니크 제약 위반 | 3-3 ✅, data 변환 3-5 ✅ |
| `DATA_IN_USE` | 409 | data: 참조 중이라 삭제 불가 (delete의 FK 제약 위반) | 3-5 ✅ |
| `PAYLOAD_TOO_LARGE` | 413 | web: 업로드 크기 초과 | 3-4 ✅ |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | web: Content-Type 오류 | 3-4 ✅ |
| `SYSTEM_ERROR` | 500 | web: 처리하지 않은 예외. `SystemException(cause)` | 3-3 ✅ |
| `SERVICE_UNAVAILABLE` | 503 | web·data: DB·다른 서비스 장애 | 3-3 ✅ |

- 이유: 흔한 CRUD 오류(없음·중복)마다 서비스가 `ORG_AGENT_NOT_FOUND` 같은 코드를 만들지 않게 한다. 범용 코드는 클라이언트가 코드만으로 대상을 구분할 수 없으므로(`detail`에는 나온다) 두 개로 제한한다.
- 검토한 대안: 범용 템플릿을 넓게 허용(필수값 누락, 수정 불가 등). 원본 workspace는 이 방식으로 공통 템플릿이 60개를 넘고 비슷한 문구가 반복됐다(`exception_common_required2` 등). 범용 코드를 추가하려면 이 문서에서 결정한다.
- enum 상수는 그 코드를 내는 변환 코드와 함께 추가한다(쓰는 곳 없는 코드를 두지 않는다).
- 표에 없는 Spring MVC 예외(파라미터 누락·타입 오류·406 등)는 응답 상태를 Spring이 정한 값으로 두고, 코드는 4xx면 `INVALID_INPUT`, 5xx면 `SYSTEM_ERROR`(503은 `SERVICE_UNAVAILABLE`)로 준다 (frmk-web `GlobalExceptionHandler`).
- 파일 관련 코드(예: 파일 없음)는 파일 기능을 만들 때 정한다.

**DB 예외 변환 (frmk-data)**

**결정: frmk-data가 모든 Mapper 호출을 감싸 PostgreSQL 제약 위반을 에러 코드로 바꾼다. 변환은 Mapper에서 하므로 HTTP 요청·배치·이벤트 수신 어디서나 같은 코드가 나온다 (2026-12-17).**

| DB 오류 (SQLState) | 결과 |
|---|---|
| 유니크 제약 위반 (`23505`) | `DUPLICATED`. 인자는 `"데이터"` 고정 → "데이터이(가) 이미 등록되어 있습니다." |
| FK 제약 위반 (`23503`), delete | `DATA_IN_USE` |
| FK 제약 위반 (`23503`), insert·update | `SYSTEM_ERROR`. 없는 부모를 참조한 것이므로 부모 확인을 빠뜨린 버그다 |
| 그 외 | 바꾸지 않는다 (처리기가 `SYSTEM_ERROR`로 응답) |

- `DUPLICATED`의 인자: DB 오류에서는 어떤 값이 중복인지 사용자에게 보일 말을 만들 수 없다. 제약 이름은 로그(첫 줄)에만 남긴다. 중복된 값이 담긴 상세(Detail) 줄은 개인정보일 수 있어 남기지 않는다. 사용자에게 대상을 보여야 하면 서비스가 등록 전에 확인하고 `DUPLICATED`를 직접 던진다.
- 변환 뒤에도 PostgreSQL 트랜잭션은 이미 실패 상태다. `DUPLICATED`를 잡아서 같은 트랜잭션에서 다른 SQL을 이어 실행하지 않는다.
- 검토한 대안: web의 `GlobalExceptionHandler`가 Spring `DataIntegrityViolationException`을 처리. 단순하지만 web이 DB 오류를 알아야 하고, 배치·이벤트에서는 변환되지 않는다.

**에러 코드 형식: 이름 코드 (2026-12-16 번호 형식에서 변경)**

- 처음에는 `{약어}-{4자리}`(예: `COMM-0003`) 번호 형식으로 정했다. 응답·로그만 보고 뜻을 알 수 없어 이름 형식으로 바꿨다.
- 이유: 클라이언트·운영자가 코드표 없이 뜻을 안다. Google API(`NOT_FOUND`)와 같은 방식이다.
- 단점: enum 상수 이름이 API 계약이 된다. 이름을 바꾸면 클라이언트의 분기 코드가 깨진다. → `ErrorCodeVerifier`가 코드와 상수 이름이 같은지 검사해, 이름을 바꾸면 테스트가 실패하고 계약 변경이 드러난다. 이름을 바꿔야 하면 호환을 깨는 변경으로 다룬다(`git.md` §2 `!`).
- 검토한 대안: frmk 공통 코드만 이름으로 바꾸고 서비스는 번호 유지. 형식이 두 가지가 되어 검증 규칙과 클라이언트 처리가 갈라진다.

### 1.3 서비스 간 호출 시 처리

| 받은 상태 | 호출하는 쪽의 행동 |
|---|---|
| `4xx` | 재시도하지 않는다 (요청이 틀림). 업무 에러로 처리한다 |
| `5xx`, 타임아웃 | 정해진 횟수만 재시도하고, 계속 실패하면 차단한다 (circuit breaker, frmk 제공) |

### 1.4 금액 JSON

**결정: 금액·요율(`BigDecimal`)은 JSON 문자열로 보낸다. 예: `{"premium": "1250000.10", "rate": "0.035"}`**

- 이유: JSON 숫자는 JavaScript가 double로 읽어 자릿수·정밀도가 바뀔 수 있다(`1250000.10` → `1250000.1`). 이벤트(`event.md` §3 규칙 3)와 같은 규칙이다.
- 지수 표기 없이(`1E+3` → `"1000"`), 소수 자릿수는 값 그대로 보낸다.
- 요청은 문자열·숫자를 모두 받는다. 숫자로 받아도 double을 거치지 않고 `BigDecimal`로 읽는다.
- 강제: frmk-web이 모든 `BigDecimal`에 적용한다(`BigDecimalAsStringSerializer`).
- 검토한 대안: 숫자 그대로. 화면 처리는 편하지만 정밀도 문제가 남고 이벤트 규칙과 달라진다.

### 1.5 사용자·추적 헤더

**결정: gateway는 JWT를 검증한 뒤 사용자 정보를 내부 헤더로 넘긴다. 서비스는 이 헤더만 믿는다 (ADR 0004).**

| 헤더 | 값 | 넣는 곳 |
|---|---|---|
| `X-User-Id` | 사용자 ID | gateway. 클라이언트가 보낸 같은 이름 헤더는 지운다 |
| `X-User-Roles` | 역할 목록, 쉼표 구분 (`AGENT,MANAGER`) | gateway. 클라이언트가 보낸 값은 지운다 |
| `traceparent` | W3C Trace Context (`00-{traceId}-{spanId}-{flags}`) | gateway·서비스. Micrometer Tracing이 자동으로 만들고 전달한다 |

- 헤더 이름 상수는 frmk-core `UserHeaders`에 있다. gateway(Phase 4)도 이 상수를 쓴다.
- 서비스는 `UserContextHolder.require()` / `requireRole(역할)`로 사용자를 꺼낸다. 없으면 `UNAUTHORIZED`(401), 역할이 없으면 `ACCESS_DENIED`(403).
- `UserContext`·`UserContextHolder`는 frmk-core(`com.insuranceerp.frmk.core.user`)에 있다. frmk-data가 감사 컬럼을 채울 때 같은 값을 읽기 때문이다(data는 web을 의존할 수 없다, ADR 0007). HTTP 요청은 frmk-web 필터가 채우고, 배치·이벤트 수신은 frmk가 시스템 사용자를 넣는다. `set`/`clear`는 frmk 전용이다 (2026-12-17 frmk-web에서 옮김).
- `BaseReq.requestUserId`는 본문·쿼리 값을 무시하고 `X-User-Id`로 덮어쓴다. 헤더가 없으면 `null`이다. 다른 사람 ID로 감사 컬럼을 위조하지 못하게 하기 위해서다.
- 검토한 대안: JWT를 그대로 넘기고 서비스도 서명을 재검증. 내부망이 뚫려도 위조할 수 없지만, ADR 0004(검증은 gateway)를 바꾸고 모든 서비스에 Security 설정이 필요하다.
- 한계: 서비스를 gateway 없이 직접 호출할 수 있으면 헤더를 위조할 수 있다. 서비스는 내부망에서만 접근 가능하게 둔다(ADR 0004 Consequences, Phase 9 배포 설정).
- traceId는 에러 응답의 `traceId`와 로그(`[traceId-spanId]`)에 함께 남는다. 사용자가 알려 준 `traceId`로 로그를 찾는다. 추적 서버로 보내는 전송기(exporter)는 관측성 단계(Phase 9)에서 붙인다.

## 2. URL

```
/{서비스}/{기능}/{resource}
예) /commission/allowance/allowances
    /organization/agent/grade-histories
```

- `{서비스}`는 gateway 라우팅 기준이고, `{기능}`은 패키지와 같다 (`code.md` §1).
- resource 이름은 **케밥케이스, 복수형**으로 쓴다. 동사는 쓰지 않는다.
- 다건 처리는 `/bulk`를 붙인다.

| 메서드 | 단건 | 다건 |
|---|---|---|
| GET | `/{id}` 또는 query string | - |
| POST | `/` | `/bulk` |
| PATCH | `/{id}` | `/bulk` |
| DELETE | `/{id}` | `/bulk` |

강제 수단: **skill** (Controller skeleton) + **hook** (URL 패턴 검사)

## 3. 요청·검색 파라미터

- GET 검색 조건은 객체(`@ModelAttribute`)로, POST/PATCH는 `@RequestBody @Valid`로 받는다.
- 검색 파라미터 이름은 to-be 컬럼명을 기준으로 짓는다.
  - 단일 값: 컬럼명 그대로 (`orgCd`)
  - 범위: `strt`/`end` 접두어 (`strtClsnYymm`, `endClsnYymm`)
  - LIKE: `Lk` 접미어 (`orgNmLk`)

**정렬 (`sortBy`)**

- 형식: 필드 이름을 쉼표로 나열하고, 내림차순은 앞에 `-`를 붙인다. 예: `sortBy=-aplyYymm,agentId` → `aply_yymm DESC, agnt_id ASC`. 비어 있으면 기능마다 정한 기본 정렬을 쓴다.
- 서비스는 frmk-data `SortColumns`에 허용할 필드 → 컬럼과 기본 정렬을 등록하고, `toOrderBy(sortBy)`가 만든 값만 XML의 `ORDER BY ${orderBy}`에 넣는다(`BaseSearchMapper`의 `orderBy` 파라미터, `code.md` §3.1). 허용하지 않은 필드면 `INVALID_INPUT`(400).
- 이유: `sortBy`는 클라이언트 입력이라 `${sortBy}`로 넣으면 SQL injection이 된다. 정렬은 `#{}`로 바인딩할 수 없어 허용 목록이 유일한 방어다.
- 검토한 대안: `sortBy=aplyYymm,desc`(Spring Data 형식). 정렬 기준을 여러 개 쓰면 파라미터를 반복해야 한다.

강제 수단: **skill**

## 4. 버전

- 지금은 URL에 버전을 넣지 않는다 (내부 API).
- 호환이 깨지는 변경이 필요하면 새 resource를 만들거나 `/v2`를 붙이고, 이 결정은 ADR로 남긴다.
