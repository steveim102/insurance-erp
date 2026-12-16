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
    ├── Allowance.java            (도메인)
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
| 2 | 다른 기능은 그 기능의 **Service만** 호출한다. 다른 기능의 Mapper·도메인 내부를 직접 쓰지 않는다 | 기능 우선 구조의 단점(경계가 흐려짐) 완화 | build (ArchUnit) |
| 3 | 다른 **서비스**의 코드는 import하지 않는다. 공유 코드는 `frmk`에 둔다 | 서비스 독립 배포 (`service-boundaries.md` §3) | build (Maven 의존성 없음) |
| 4 | `@Transactional`은 Service에만 선언한다 | Controller·Mapper에서의 트랜잭션 혼선 방지 | build (ArchUnit) |

## 3. 이름 규칙

| 역할 | 패턴 | 예 |
|---|---|---|
| 도메인 | `[Entity]` (Entity, VO 접미사 쓰지 않음) | `Allowance` |
| Service / Mapper / Controller | `[Entity]Service` / `[Entity]Mapper` / `[Entity]Controller` | `AllowanceService` |
| 조회 / 등록 / 수정 요청 | `[Entity]Req` / `[Entity]AddReq` / `[Entity]ModifyReq` | `AllowanceAddReq` |
| 응답 | `[Entity]Res` — 조인 결과·민감정보 제외가 필요할 때만 | `AllowanceRes` |

Service 메서드: `add` · `adds` · `modify` · `modifys` · `remove` · `removes` · `findOne` · `findList` · `findPage`

강제 수단: **skill** (skeleton 생성 시 자동 적용) + **CLAUDE.md**

### 3.1 frmk 공통 클래스: `Base` 접두어

frmk가 **상속·구현용으로 제공하는** 공통 클래스와 인터페이스는 `Base` 접두어로 통일한다 (`Common`, `Abstract` 접두어는 쓰지 않는다).

| 클래스 | 용도 | 쓰는 곳 |
|---|---|---|
| `BaseDomain` | 생성자·수정자·일시 등 감사(audit) 필드 | 도메인이 상속 |
| `BaseReq` | 등록·수정·비페이징 조회 요청 공통 (요청자 정보) | `[Entity]AddReq`, `[Entity]ModifyReq`가 상속 |
| `BasePageReq` | `page`, `pageSize`, `sortBy` | `[Entity]Req`(페이징 조회)가 상속 |
| `BasePageResponse<T>` | `{content, page, pageSize, totalCount}` | `findPage` 반환 (`api.md` §1.1) |
| `BaseMapper<T>` | 기본 CRUD(insert/update/delete/select) | `[Entity]Mapper`가 상속 |
| `BaseErrorCode` | 업무 에러 코드 인터페이스 | 서비스별 에러 코드 enum이 구현 (`api.md` §1.2) |

- 이유: 이름만 보고 "frmk가 제공하는 부모"인지 바로 알 수 있고, skill·hook이 `Base*` 상속 여부를 검사하기 쉽다.
- 공통 유틸리티·설정(예외 처리기, 필터)은 상속용이 아니므로 `Base`를 붙이지 않는다.
- 서비스 코드에서 새 클래스에 `Base` 접두어를 쓰지 않는다 (frmk 전용).

강제 수단: **build** (ArchUnit: `Base*`는 frmk 패키지에만) + **skill**

## 4. 금액 규칙 (보험 품질 핵심)

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 금액·요율은 `BigDecimal`만 쓴다. `double`/`float` 금지 | 부동소수점 오차 = 보험금·수수료 사고 | build (ArchUnit) + hook |
| 2 | 반올림은 `RoundingMode`를 항상 명시한다 | 반올림 방식 누락은 원 단위 오차 | hook |
| 3 | 금액 계산 메서드는 단위 테스트가 반드시 있다 | 성공 기준: **금액 계산 테스트 누락 0건** | hook (커밋 시) + build |

> "금액 계산 메서드"를 어떻게 식별할지(어노테이션 / 이름 규칙 / 패키지)는 `02-agent-framework/`에서 정한다.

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
- 설정 위치: `frmk/frmk-parent/pom.xml` (`02-agent-framework/enforcement.md` §4.2). IDE 설정은 `guides/dev-setup.md` §5.
