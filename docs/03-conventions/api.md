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
  "code": "COMM-0003",
  "traceId": "8f3a...",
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
| 3 | 업무 에러 코드는 `{서비스 약어}-{4자리}` (예: `COMM-0003`, `ORG-0001`). 서비스별 enum으로 정의하고 frmk의 `BaseErrorCode` 인터페이스를 구현한다 | skill + CLAUDE.md |
| 4 | `traceId`를 항상 넣는다 (로그 추적용) | frmk 자동 |

### 1.3 서비스 간 호출 시 처리

| 받은 상태 | 호출하는 쪽의 행동 |
|---|---|
| `4xx` | 재시도하지 않는다 (요청이 틀림). 업무 에러로 처리한다 |
| `5xx`, 타임아웃 | 정해진 횟수만 재시도하고, 계속 실패하면 차단한다 (circuit breaker, frmk 제공) |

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

강제 수단: **skill**

## 4. 버전

- 지금은 URL에 버전을 넣지 않는다 (내부 API).
- 호환이 깨지는 변경이 필요하면 새 resource를 만들거나 `/v2`를 붙이고, 이 결정은 ADR로 남긴다.
