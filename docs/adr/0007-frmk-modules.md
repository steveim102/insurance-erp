# 0007. frmk 모듈 구성과 POM 배치

- 상태: 승인됨
- 일자: 2026-12-15

## Context

- Phase 3에서 frmk를 만든다. 기획서는 frmk를 "core / web / batch"로 적었지만, 그 뒤 설계에서 frmk가 맡을 기능이 늘었다: MyBatis `BaseMapper`(`code.md` §3.1), outbox·이벤트 봉투(`communication.md` §3, `event.md` §2), 공통 예외 처리기·`traceId`(`api.md` §1.2).
- frmk를 쓰는 앱의 필요가 서로 다르다. gateway는 DB·Kafka를 쓰지 않고, 도메인 서비스는 MVC·MyBatis·Kafka를 모두 쓰며, batch worker는 Spring Batch를 쓴다.
- ADR 0006은 "버전은 frmk 부모 POM 한 곳에서만 관리한다"고 정했다. 부모 POM을 어디에 두고 누가 상속할지 정해야 한다.
- 모듈 경계와 POM 구조는 모든 서비스의 `pom.xml`이 의존하므로, 서비스가 생긴 뒤에 바꾸기 비싸다.

## Decision

**frmk를 기능별 5개 모듈(`frmk-core`, `frmk-web`, `frmk-data`, `frmk-event`, `frmk-batch`)로 나누고, 부모 POM은 `frmk/frmk-parent`에 둔다. 루트 `pom.xml`은 빌드 목록(집계)만 맡는다.**

| 모듈 | 내용 | 주요 의존성 |
|---|---|---|
| `frmk-core` | `BaseEntity`(엔티티 부모)·`Base*` DTO, `BaseErrorCode`, 예외 체계, 금액 유틸, 사용자 컨텍스트 | 최소 (Spring 의존 최소화) |
| `frmk-web` | 공통 예외 처리기, `traceId`, 사용자 헤더 → 사용자 컨텍스트 | core, Spring MVC |
| `frmk-data` | `BaseMapper`·`BaseSearchMapper`, MyBatis 공통 설정, 감사 컬럼, DB 예외 변환 | core, MyBatis, JDBC |
| `frmk-event` | outbox, 이벤트 봉투, 수신 이력 | core, data, Kafka |
| `frmk-batch` | Job 실행·이력·재처리 공통 | core, data, Spring Batch |

> 2026-12-17: 사용자 컨텍스트(`UserContext`·`UserContextHolder`)를 web에서 core로 옮겼다. data가 감사 컬럼을 채울 때 필요한데 data는 web을 의존할 수 없고, 배치·이벤트 수신에도 같은 값이 있어야 하기 때문이다. web은 헤더를 읽어 채우는 필터만 가진다 (`api.md` §1.5).
>
> 2026-12-17: `BaseDomain`을 `BaseEntity`(`core.entity`)로, `BaseReq`·`BasePageReq`·`BasePageResponse`를 `core.dto`로 나눴다. 엔티티를 API 요청·응답에 그대로 쓰지 않게 패키지로 구분한다 (`code.md` §3.2).

1. **필요한 것만 의존한다**: 앱은 쓰는 모듈만 넣는다. gateway는 core만 쓰고, DB·Kafka 의존성을 끌고 오지 않는다. 쓰지 않는 auto-configuration이 켜지거나 DataSource 설정을 요구하는 문제가 생기지 않는다.
2. **모듈 경계가 의존 방향을 강제한다**: core는 web·data를 모르고, web은 data를 모른다. 잘못된 방향의 import는 컴파일 오류가 된다. 규칙을 문서가 아니라 build로 강제한다(`enforcement.md` §1).
3. **부모 POM 한 곳에서 버전 관리**: `frmk-parent`가 Spring Boot·Spring Cloud BOM과 공통 플러그인(Enforcer, Spotless, `core.hooksPath` 설정)을 가진다. frmk 모듈, platform, services, batch가 모두 이를 상속한다. ADR 0006의 "frmk 부모 POM"과 같은 위치다.
4. **집계와 상속 분리**: 루트 `pom.xml`은 `<modules>`로 함께 빌드할 목록만 가진다. 빌드 목록을 바꿔도 상속 설정은 바뀌지 않는다.
5. **auto-configuration으로 켠다**: 각 모듈은 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`에 설정을 등록한다. 서비스는 의존성만 넣으면 되고, frmk 패키지를 `@ComponentScan`하지 않는다.

## 검토한 대안

- **core / web / batch 3개 모듈 (기획서 그대로)**
  - 검토 이유: 원본 aplus-world frmk와 같은 구성이고 모듈 수가 적다.
  - 채택하지 않은 이유: MyBatis·Kafka를 core에 넣어야 해서 DB·Kafka를 쓰지 않는 gateway까지 이 의존성을 끌고 온다. 기능별 의존 방향을 build로 강제할 수 없다.
- **단일 모듈 + 조건부 auto-configuration**
  - 검토 이유: 관리할 모듈이 가장 적다. `@ConditionalOnClass` 등으로 기능을 끌 수 있다.
  - 채택하지 않은 이유: 의존성을 `optional`로 선언하고 앱이 직접 다시 넣어야 해서 실수 여지가 크다. 모듈 내부의 의존 방향은 build로 강제할 수 없다.
- **루트 `pom.xml`이 집계와 부모를 겸함**
  - 검토 이유: 파일이 하나 적고, 단일 저장소에서 흔한 방식이다.
  - 채택하지 않은 이유: 빌드 목록을 바꿔도 모든 모듈의 부모가 바뀐 것이 되어 영향 범위가 불분명하다. ADR 0006이 정한 "frmk 부모 POM"과 위치가 어긋난다.

## Consequences

| 단점 | 완화책 |
|---|---|
| 모듈이 5개라 버전·설정 관리 지점이 늘어난다 | 버전은 `frmk-parent`에서만 관리하고, frmk 모듈은 같은 버전(`${revision}`)으로 함께 올린다 |
| 서비스가 어떤 모듈을 넣어야 하는지 헷갈릴 수 있다 | 앱 종류별 조합을 `frmk/CLAUDE.md`에 적고, Phase 5 서비스 생성 skill이 기본 조합을 넣는다 |
| 기능 하나가 여러 모듈에 걸치면(예: outbox는 data + event) 경계 판단이 필요하다 | 의존 방향은 core ← web / data ← event / batch로 고정하고, 역방향이 필요하면 설계를 다시 본다 |
| 기획서의 "core / web / batch" 표현과 달라진다 | 기획서 §4.2·§5·§7을 이 ADR에 맞게 고친다. 원본 aplus-world 설명(§1, §4.1)은 as-is이므로 그대로 둔다 |
