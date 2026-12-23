# 코드 컨벤션 (Code)

- 상태: 초안
- 일자: 2026-12-08
- 관련: `01-architecture/service-boundaries.md`

> **강제 수단** 칸: 규칙을 누가 지키게 하는지 적는다. `02-agent-framework/`의 작업 목록이 된다.
> - **build**: 테스트·ArchUnit으로 빌드 실패 · **hook**: 커밋/편집 시 차단 · **skill**: 규칙대로 코드 생성 · **CLAUDE.md**: 안내만

## 1. 패키지 구조: 기능 우선

**결정: 기능(feature) 단위로 패키지를 나눈다.**

- 이유: 기능 하나가 폴더 하나에 모이므로, skill이 폴더 단위로 skeleton을 한 번에 생성할 수 있다 (성공 기준: entity → API skeleton 30분 → 15분).
- 검토한 대안 — 레이어 우선(`controller/`, `service/`, `mapper/`): 익숙하고 레이어 검사가 쉽지만, 기능 하나를 고칠 때 패키지 3~4곳을 오가야 한다.

```
com.insuranceerp.{서비스}.{기능}
                                   예: com.insuranceerp.commission.allowance
├── AllowanceController.java
├── AllowanceService.java
├── AllowanceMapper.java          (+ resources/.../allowance/AllowanceMapper.xml)
└── domain/
    ├── Allowance.java            (엔티티)
    ├── AllowanceReq.java         (조회)
    ├── AllowanceAddReq.java      (등록)
    ├── AllowanceModifyReq.java   (수정)
    └── AllowanceRes.java         (필요할 때만)
```

- 서비스 하나가 모듈 하나다. 업무 로직과 Controller를 다른 모듈로 나누지 않는다 (서비스가 배포 단위).

## 2. 의존 규칙

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 기능 안에서는 Controller → Service → Mapper 방향으로만 호출한다 | 레이어 책임 분리 | build (ArchUnit) |
| 2 | 다른 기능은 그 기능의 **Service만** 호출한다. 다른 기능의 Mapper·엔티티 내부를 직접 쓰지 않는다 | 기능 우선 구조의 단점(경계가 흐려짐) 완화 | build (ArchUnit) |
| 3 | 다른 **서비스**의 코드는 import하지 않는다. 공유 코드는 `frmk`에 둔다 | 서비스 독립 배포 (`service-boundaries.md` §3) | build (Maven 의존성 없음) |
| 4 | `@Transactional`은 Service에만 선언한다 | Controller·Mapper에서의 트랜잭션 혼선 방지 | build (ArchUnit) |

## 3. 이름 규칙

| 역할 | 패턴 | 예 |
|---|---|---|
| 엔티티 | `[Entity]` (Entity, VO 접미사 쓰지 않음) | `Allowance` |
| Service / Mapper / Controller | `[Entity]Service` / `[Entity]Mapper` / `[Entity]Controller` | `AllowanceService` |
| 조회 / 등록 / 수정 요청 | `[Entity]Req` / `[Entity]AddReq` / `[Entity]ModifyReq` | `AllowanceAddReq` |
| 응답 | `[Entity]Res` — 조인 결과·민감정보 제외가 필요할 때만 | `AllowanceRes` |

Service 메서드: `add` · `adds` · `modify` · `modifys` · `remove` · `removes` · `findOne` · `findList` · `findPage`

강제 수단: **skill** (skeleton 생성 시 자동 적용) + **CLAUDE.md**

### 3.1 frmk 공통 클래스: `Base` 접두어

frmk가 서비스에 제공하는 **기본 타입**(상속·구현할 부모, 서비스가 그대로 쓰는 기본 값 집합)은 `Base` 접두어로 통일한다 (`Common`, `Abstract` 접두어는 쓰지 않는다).

| 클래스 | 용도 | 쓰는 곳 |
|---|---|---|
| `BaseEntity` | 생성자·수정자·일시 등 감사(audit) 필드. insert·update 때 frmk-data가 채운다 (`core.entity`) | 엔티티가 상속 |
| `BaseReq` | (`core.dto`) 등록·수정·비페이징 조회 요청 공통. `requestUserId`(요청자)는 frmk-web이 인증 정보로 채운다 | `[Entity]AddReq`, `[Entity]ModifyReq`가 상속 |
| `BasePageReq` | (`core.dto`) `page`(1부터, 기본 1), `pageSize`(기본 20, 최대 1000), `sortBy` | `[Entity]Req`(페이징 조회)가 상속 |
| `BasePageResponse<T>` | (`core.dto`) `{content, page, pageSize, totalCount}` | `findPage` 반환 (`api.md` §1.1) |
| `BaseMapper<T>` | 기본 CRUD 메서드 이름 고정: `insert`·`update`·`delete`·`selectOne`, 다건 `insertList`·`updateList`·`deleteList`. 키는 엔티티 객체로 받는다. SQL은 frmk가 만들지 않고 `[Entity]Mapper.xml`에 쓴다. 다건은 단건을 한 건씩 부르는 default 메서드라 XML이 필요 없다(한 문장 SQL이 필요하면 Mapper에 다시 선언하고 XML에 쓴다) | `[Entity]Mapper`가 상속 |
| `BaseSearchMapper<R, S>` | 검색 조회 메서드 이름 고정: `selectList(req, orderBy)`(페이지 무시, 전부)·`selectPage(req, orderBy)`·`selectCount(req)`. `R`은 `BasePageReq`를 상속한 검색 조건, `S`는 한 건 결과(엔티티 또는 조인한 `[Entity]Res`). XML에서 `#{req.필드}`, `ORDER BY ${orderBy}`, `LIMIT #{req.pageSize} OFFSET #{req.offset}`로 쓴다. `BaseMapper`와 따로 둬 결과 타입을 엔티티에 묶지 않는다 (2026-12-18). 검토한 대안: `BaseMapper<T, R>` 하나로 통합(결과가 엔티티로 고정되고, 검색 화면이 없는 Mapper도 `R`을 정해야 한다) | 검색 화면이 있는 `[Entity]Mapper`가 `BaseMapper`와 함께 상속 |
| `BaseErrorCode` | 공통 에러 코드 enum (`DATA_NOT_FOUND`, `DUPLICATED` 등) | 서비스가 그대로 던짐 (`api.md` §1.2) |

- 이유: 이름만 보고 "frmk가 제공하는 부모"인지 바로 알 수 있고, skill·hook이 `Base*` 상속 여부를 검사하기 쉽다.
- 공통 유틸리티·설정(예외 처리기, 필터, `MoneyUtils`, `ErrorCodeVerifier`)은 기본 타입이 아니므로 `Base`를 붙이지 않는다.
- 예외: 서비스 에러 코드 enum이 구현하는 인터페이스는 `ErrorCode`다(`Base` 없음). 업무 코드에서 공통 코드를 `BaseErrorCode.DATA_NOT_FOUND`로 쓰는 것이 자연스러워, `Base`를 공통 코드 enum에 주었다 (2026-12-16). 처음 이름은 인터페이스 `BaseErrorCode`, 공통 코드 `FrmkErrorCode`였다. `Frmk`는 업무 개발자에게 뜻이 와닿지 않는 내부 이름이라 바꿨다.
- 서비스 코드에서 새 클래스에 `Base` 접두어를 쓰지 않는다 (frmk 전용).

강제 수단: **build** (ArchUnit: `Base*`는 frmk 패키지에만) + **skill**

### 3.2 엔티티와 DTO

**결정: 테이블에 대응하는 객체는 엔티티(`BaseEntity` 상속), API로 주고받는 객체는 DTO(`Req`/`Res`)로 구분한다. 입력은 항상 DTO로 받고, 출력은 필요할 때만 DTO를 만든다 (2026-12-17).**

| | 엔티티 | DTO |
|---|---|---|
| 정체 | 식별자(PK)로 구별되는 업무 대상. 테이블 한 행 | 경계(API·화면)를 넘어 데이터를 나르는 그릇. 식별자 개념이 없다 |
| 모양을 정하는 것 | 테이블 | 쓰는 쪽(화면, API 계약) |
| 예 | `Allowance extends BaseEntity` | `AllowanceAddReq extends BaseReq`, `AllowanceRes` |
| frmk 패키지 | `com.insuranceerp.frmk.core.entity` | `com.insuranceerp.frmk.core.dto` |

- 입력을 DTO로 받는 이유: 요청 본문을 엔티티에 바로 바인딩하면 클라이언트가 상태 코드·계산 금액·감사 컬럼 같은 필드를 넣을 수 있다(mass assignment). 등록·수정마다 필수값이 다르고, 컬럼 이름을 바꿔도 API 계약이 깨지지 않는다.
- 출력은 엔티티를 그대로 돌려줘도 된다. 조인 결과를 돌려주거나 민감정보를 빼야 할 때만 `[Entity]Res`를 만든다. 클래스와 변환 코드가 끝없이 늘지 않게 하는 절충이다.
- 엔티티는 JPA `@Entity`가 아니다. MyBatis가 SQL로 읽고 쓴다. `jakarta.persistence`를 쓰지 않는다.
- 이름: 처음에는 `BaseDomain`(패키지 `core.domain`에 요청·응답 클래스와 함께)이었다. "도메인"은 업무 영역 전체를 뜻해 클래스 종류를 가리키지 못하고, 한 패키지에 엔티티와 DTO가 섞여 있어 바꿨다. 검토한 대안: `BaseDto`(엔티티는 나르는 그릇이 아니라 업무 대상이고, Req/Res와 구분이 사라진다).

강제 수단: **build** (ArchUnit: `jakarta.persistence` 사용 금지, Controller 입력에 엔티티 금지, 3-7) + **skill**

## 4. 금액 규칙 (보험 품질 핵심)

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 금액·요율은 `BigDecimal`만 쓴다. `double`/`float` 금지 | 부동소수점 오차 = 보험금·수수료 사고 | build (ArchUnit) + hook |
| 2 | 반올림은 `RoundingMode`를 항상 명시한다 | 반올림 방식 누락은 원 단위 오차 | hook |
| 3 | 금액 계산 메서드는 단위 테스트가 반드시 있다 | 성공 기준: **금액 계산 테스트 누락 0건** | hook (커밋 시) + build |

**금액 계산 메서드 식별: `@MoneyCalc`** (frmk-core `com.insuranceerp.frmk.core.money`)

- 금액·요율을 받아 금액을 계산(곱셈·나눗셈·반올림·절사·배분·합산)하는 메서드에 붙인다. hook(H03)과 ArchUnit이 이 어노테이션으로 대상을 찾는다.
- 이유: 이름·패키지 제약 없이 정확히 찾는다. 검토한 대안: 이름 규칙(`calc*`, 금액이 아닌 계산도 걸리고 이름을 바꾸면 빠짐), 패키지 규칙(`..calc..`, 기능 우선 패키지에 층이 하나 늘어남).
- 붙이기를 잊는 것은 hook이 잡지 못한다. skill 템플릿과 리뷰가 보완한다.

**금액 유틸: `MoneyUtils`** (BigDecimal 정적 유틸)

| 메서드 | 용도 |
|---|---|
| `multiply` / `divide(a, b, scale, RoundingMode)` | 곱셈·나눗셈 후 자리 맞춤. 무한소수에서도 실패하지 않음 |
| `round(amount, scale, RoundingMode)`, `toWon(amount, RoundingMode)` | 자리 맞춤, 원 단위 |
| `roundToUnit(amount, unit, RoundingMode)` | 10원·100원 단위 절사·반올림 |
| `sum(amounts)` | 합계. `null` 요소가 있으면 실패 |
| `nullToZero`, `isSameAmount` | `null`을 드러나게 0으로, 자릿수 무시 비교(`100` = `100.00`) |

- 반올림이 생기는 메서드는 `RoundingMode`가 필수 인자다. 기본값을 두지 않는다. 반올림·절사 방식은 상품·업무마다 다르고, 호출하는 코드에서 보여야 리뷰할 수 있다.
- `double`을 받는 메서드는 두지 않는다. `null`을 0으로 자동 변환하지 않는다(빠진 금액이 숨는다).
- 검토한 대안: `Money` 값 객체. 타입으로 금액을 구분해 가장 안전하지만, MyBatis TypeHandler·Jackson 직렬화·이벤트 계약까지 data·web·event 모듈 전체에 작업이 퍼진다.
- 음수의 `DOWN`은 0 쪽으로 절사한다(`-12,345` → `-12,340`). 음의 무한대 쪽은 `FLOOR`를 쓴다.

## 5. 문서로 두지 않고 skill 템플릿으로 옮길 것

아래 세부 규칙은 사람이 읽는 규칙보다 **생성 템플릿**이 맞으므로 skeleton skill에 넣는다.

- Domain/Req/Res 클래스 패턴(Lombok 어노테이션, `addOf`/`modifyOf` 정적 팩토리)
- Validation 어노테이션·정규식 목록, `@Size`를 컬럼 길이에서 생성
- Mapper 메서드 선언 순서, extended XML 규칙, SQL ID 주석
- 클래스·메서드 주석 형식

## 6. 코드 스타일

**결정: Java 코드 스타일은 Palantir Java Format으로 통일하고, build(Spotless)가 강제한다.**

| 항목 | 값 |
|---|---|
| 들여쓰기 | 공백 4칸 |
| 줄 길이 | 120자 |
| import | 정렬, 쓰지 않는 import 제거 |
| 람다·스트림 체이닝 | 호출마다 줄을 나눈다 |

- 이유: 설정 항목이 없는 포맷터라 스타일 논쟁과 설정 파일 관리가 없다. google-java-format 기반이지만 4칸·120자라 기존 Java 코드와 모양이 가깝고, 체이닝을 호출마다 나눠 금액 계산 흐름을 읽기 쉽다.
- 검토한 대안: Google AOSP(100자, 체이닝 줄바꿈이 덜 읽기 쉬움), Eclipse 포맷터 XML(규칙을 직접 정하고 관리해야 함).
- 강제: `mvn verify`에서 `spotless:check`가 어긋난 파일을 찾으면 빌드가 실패한다. `mvn spotless:apply`로 고친다. 빌드가 자동으로 고치게(apply) 하지 않는 이유: 검사가 아니게 되어 CI가 어떤 스타일이든 통과시킨다.
- 설정 위치: `frmk/frmk-parent/pom.xml` (`02-agent-framework/enforcement.md` §4.2). IDE 설정은 `guides/dev-setup.md` §5·§6.
