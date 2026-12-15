# Phase 1 회고: 설계

- 기간: 2026-12-07 ~ 2026-12-11 (overview v0.4 ~ v0.10)
- 산출물: `docs/01-architecture/`, `docs/02-agent-framework/enforcement.md`, `docs/03-conventions/`, ADR 0001~0006, `adr-write` skill

## 1. 결정

| 주제 | 결정 | 근거 |
|---|---|---|
| 목적·목표 | AI 에이전트 구축이 목적, 품질 > 생산성. 학습용이 아니라 운용 가능한 완제품 | overview v0.4, v0.9 |
| 저장소 구조 | 모노레포 | ADR 0001 |
| 배치 worker | 도메인별 worker + 중앙 scheduler | ADR 0002 |
| 디스커버리·설정 | Spring Cloud (Eureka, Config Server). 운영은 Rocky Linux + Docker, AWS 제외 | ADR 0003 |
| 인증 | Spring Authorization Server, gateway에서 JWT 검증 | ADR 0004 |
| 메시지 브로커 | Kafka (KRaft) | ADR 0005 |
| 런타임 버전 | Java 21, Spring Boot 4.1.x, Spring Cloud 2025.1.x | ADR 0006 |
| 서비스 경계 | 업무 영역(Bounded Context)별로 나눈다 | `service-boundaries.md` |
| 서비스 간 데이터 | 다른 서비스 데이터는 이벤트로 사본을 받는다 | `communication.md` |
| 데이터 저장 | PostgreSQL 서버 1개에 서비스별 스키마·DB 계정 | `data.md` |
| 컨벤션 | 코드·API·DB·이벤트·Git 컨벤션, 규칙마다 강제 수단 칸 | `03-conventions/` |
| 규칙 강제 | build / hook / skill / CLAUDE.md 4단계. 틀리면 사고가 나는 규칙은 build까지 | `enforcement.md` §1 |

## 2. 문제와 실패

| 문제 | 원인 | 결과·대응 |
|---|---|---|
| Phase 1 산출물인 `adr-write` skill이 Phase 2 말(2026-12-11)에야 만들어짐 | ADR 0001~0005를 수작업으로 쓴 뒤 skill화(원칙 3)를 하지 않고 넘어감 | Phase 2 DoD 점검 중 발견해 추가(`6553e97`) |
| 런타임 버전(ADR 0006)이 Phase 2에 와서 결정됨 | 기술 스택 표가 "초안"으로 남아 있었고, 버전을 정해야 하는 시점(frmk 착수 전)이 Phase 1 범위로 인식되지 않음 | frmk 착수 전에 결정되어 실제 영향은 없음 |
| ADR 0006 첫 조사에서 서드파티 블로그의 버전 정보로 선택지를 제시함 | 사실 확인 출처 기준이 없음 | 공식 출처(`api.spring.io`)로 재확인 후 결정 |
| Phase 1 설계 문서가 Phase 2 저장소 골격과 한 커밋(`25cb7d8`)으로 들어감 | 저장소를 Phase 2에 만들면서 Phase 1 문서를 함께 올림 | 설계 문서의 변경 이력은 overview 변경 이력 표로만 남음 |
| 문서 간 불일치: overview L0가 "서비스별 CLAUDE.md"로 남음, 업그레이드 대상에서 Spring Cloud 누락 | 결정을 한 문서에 반영하고 연결 문서를 갱신하지 않음 | 2026-12-14 컨벤션 리뷰에서 발견·정정(`d4e49c0`) |

## 3. 개선점

- **연결 문서 갱신은 skill로 강제한다.** ADR은 `adr-write`의 체크리스트로 해결했다. ADR이 아닌 결정(설계 절)도 같은 문제가 있어, 리뷰(`convention-reviewer`)가 문서 간 불일치를 보게 한다.
- **버전·지원 기간 같은 사실은 공식 출처로 확인한다.** 같은 실수가 다시 나오면 `adr-write` 절차 2단계에 넣는다(`components/adr-write.md` 실패 사례).
- **Phase 산출물 목록을 Phase 종료 시 점검한다.** 로드맵 표의 "직접 만들 AI 구성요소"를 DoD 점검 항목으로 본다.

## 4. Phase 3에 넘길 일

- ADR 0006 Consequences: Phase 9 전에 Boot 4.2 + Cloud 2026.0 업그레이드. frmk 부모 POM 한 곳에서 버전을 관리한다.
- `enforcement.md` §4의 build 항목(ArchUnit, Maven Enforcer, `flyway validate`, `core.hooksPath` 자동 설정)을 frmk와 함께 만든다.

## 5. 배운 점

- 강제규칙: build > hook > skill > CLAUDE.md => enforcement.md에 작성
- convention-reviewer 는 실제로 할거 같지않음
