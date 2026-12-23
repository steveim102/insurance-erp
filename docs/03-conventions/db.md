# DB 컨벤션 (DB)

- 상태: 초안
- 일자: 2026-12-08
- 관련: `01-architecture/data.md`, `code.md`

> 강제 수단: **build** / **hook** / **skill** / **CLAUDE.md** (`code.md` 참고)

## 1. DDL 관리: Flyway

**결정: Flyway로 테이블 변경을 관리한다.**

- 이유: 변경을 **SQL 그대로** 쓰므로 배우기 쉽다. 파일 이름의 버전이 곧 변경 이력이 된다.
- 검토한 대안
  - Liquibase: 롤백 기능이 있고 여러 DB를 지원하지만, XML·YAML 문법을 따로 배워야 한다. PostgreSQL 하나만 쓰므로 다중 DB 지원은 필요 없다.
  - 수동 스크립트: 서버마다 적용 상태가 달라질 위험이 있고, 누가 언제 무엇을 바꿨는지 남지 않는다.

### 1.1 위치와 적용

```
services/{서비스}/src/main/resources/db/migration/
  V202612081030__create_allowance.sql
  V202612091500__add_allowance_rate.sql
```

- 서비스마다 **자기 스키마에만** 적용한다. 적용 이력 테이블(`flyway_schema_history`)도 그 서비스 스키마 안에 생긴다 (`data.md` 규칙 4: 서비스별 독립 배포).
- 서비스가 시작할 때 아직 적용하지 않은 파일을 순서대로 적용한다.

### 1.2 규칙

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 파일 이름은 `V{yyyyMMddHHmm}__{설명}.sql` (설명은 snake_case) | 모노레포에서 여러 명이 동시에 만들어도 번호가 겹치지 않는다 | hook |
| 2 | **이미 커밋한 migration 파일은 고치지 않는다.** 바꿀 내용이 있으면 새 파일을 만든다 | Flyway는 checksum으로 변경을 감지해 기동을 멈춘다. 서버마다 상태가 어긋난다 | hook (기존 파일 수정 차단) + build (`flyway validate`) |
| 3 | 롤백이 필요하면 되돌리는 SQL을 **새 버전 파일**로 만든다 | Flyway 무료판은 자동 롤백이 없다 | CLAUDE.md |
| 4 | SQL에 스키마 이름을 쓰지 않는다 | `data.md` 규칙 3 | hook |

## 2. 이름 규칙

| 대상 | 규칙 | 예 |
|---|---|---|
| 공통 | 소문자 snake_case. 컬럼명은 **표준 용어 사전의 약어**를 쓴다 | `org_cd`, `aply_yymm` |
| 테이블 | `t_{이름}` | `t_allowance` |
| 시퀀스 | `s_{테이블 이름}` | `s_allowance` |
| PK (일련번호) | `{테이블 약어}_sqno` | `alwn_sqno` |
| **사본 테이블** | `t_ext_{원본 서비스 약어}_{이름}` | `t_ext_org_grade_history` |
| 이벤트 테이블 | outbox `t_outbox`, 수신 이력 `t_event_received` (DDL 원본은 frmk-event 제공, 서비스 migration으로 생성. ADR 0008) | |

- **사본 테이블**은 다른 서비스가 소유한 데이터를 이벤트로 받아 둔 것이다 (`communication.md` §2). `ext_` 접두어가 붙은 테이블은 이벤트 수신 코드만 쓰고, 업무 코드는 읽기만 한다.

강제 수단: **skill** (DDL 생성) + **hook** (`t_ext_*`에 업무 코드가 쓰기하면 경고)

## 3. 공통 컬럼과 타입

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 모든 업무 테이블에 감사 컬럼을 둔다: `frst_cret_user_id`, `frst_cret_dtm`, `last_chng_user_id`, `last_chng_dtm` | `BaseEntity`와 1:1 대응 (`code.md` §3.1) | skill |
| 1-1 | 감사 컬럼 값은 frmk-data가 채운다. insert는 4개, update는 변경자·변경 일시 2개. 넣어 둔 값도 덮어쓴다. update는 엔티티 객체로 넘긴다(키·값만 넘기면 채울 수 없다). 사용자가 없으면 실패한다 | 위조·누락 방지. 누가 바꿨는지 모르는 데이터를 남기지 않는다 | build (frmk-data `AuditInterceptor`) |
| 2 | 금액·요율은 `numeric(p, s)`만 쓴다. `real`/`double precision` 금지 | 금액 오차 방지 (`code.md` §4) | hook |
| 3 | 날짜만 필요하면 `date`, 시각까지면 `timestamp`. 연월은 `char(6)` (`yyyyMM`) | 보험 업무는 월 단위 마감이 많다 | skill |
| 4 | 테이블·컬럼에 **한글 주석**(`comment on`)을 단다 | skill이 주석에서 Validation 메시지·API 문서를 생성한다 | hook (주석 없는 DDL 경고) |
