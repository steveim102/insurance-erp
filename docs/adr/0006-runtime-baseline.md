# 0006. 런타임 기준 버전 (Java, Spring Boot, Spring Cloud)

- 상태: 승인됨
- 일자: 2026-12-11

## Context

- Phase 3에서 frmk(core / web / batch)를 만든다. 모든 서비스가 frmk에 의존하므로, frmk가 올라설 Java·Spring Boot·Spring Cloud 버전을 먼저 정해야 한다.
- 메이저 버전 변경은 전 서비스에 영향을 주는 비싼 작업이다. 운영에 올릴 완제품이 목표이므로 **OSS 보안 패치 기간**이 핵심 기준이다.
- 기존 결정과 맞아야 한다: Spring Cloud Eureka·Config Server(ADR 0003), Spring Authorization Server(ADR 0004), Kafka(ADR 0005), MyBatis(`00-overview.md` §5.2).
- 2026-12-11 기준 지원 현황 (출처: `https://api.spring.io/projects/spring-boot/generations`, `.../spring-cloud/generations`):

| Spring Boot | OSS 지원 종료 | Spring Cloud | OSS 지원 종료 |
|---|---|---|---|
| 3.5.x | 2026-06-30 (종료) | 2025.0.x | 2026-06-30 (종료) |
| 4.0.x | 2026-12-31 | 2025.1.x (Oakwood) | 2027-07-31 |
| 4.1.x | 2027-07-31 | 2025.1.x (Oakwood) | 2027-07-31 |
| 4.2.x (2026-11 출시) | 2027-12-31 | 2026.0.x (Paddington) | 2027-12-31 |

## Decision

**Java 21, Spring Boot 4.1.x, Spring Cloud 2025.1.x(Oakwood)를 기준 버전으로 쓴다.**

1. **안정성 우선**: Boot 4.1은 출시 6개월째이고 패치가 쌓였다(작성 시점 4.1.3, Cloud 2025.1.5). 4.2는 출시 3주째인 x.0 버전이라, frmk 기반을 올리기에는 초기 버그와 서드파티 라이브러리 호환 위험이 크다.
2. **지원 기간이 개발 기간을 덮는다**: Boot 4.1과 Cloud 2025.1의 OSS 지원 종료가 2027-07-31로 같다. frmk와 첫 서비스를 만드는 동안(Phase 3~5) 보안 패치를 받는다.
3. **Java 21 유지**: 기존 workspace와 같아 개발 환경·코드 참고에 추가 비용이 없다. Boot 4.1의 지원 범위(Java 17~26) 안이다.

## 검토한 대안

- **Spring Boot 4.2 + Spring Cloud 2026.0 (Paddington)**
  - 검토 이유: OSS 지원이 2027-12-31로 가장 길고, 코드가 없는 지금 최신으로 시작하면 이른 업그레이드를 피한다. Paddington은 Gateway·Config 등의 CVE를 다수 고쳤다.
  - 채택하지 않은 이유: 출시 3주째라 안정성이 검증되지 않았다. 프레임워크 기반은 안정성을 먼저 본다.
- **Spring Boot 4.0 / 3.5**
  - 검토 이유: 자료와 사례가 많다.
  - 채택하지 않은 이유: 4.0은 OSS 지원이 2026-12-31에 끝나고, 3.5는 이미 끝났다.
- **Java 25 (LTS)**
  - 검토 이유: 최신 LTS이고 Boot 4 세대가 권장한다. 지원 기간이 더 길다.
  - 채택하지 않은 이유: 기존 workspace·개발 환경과 같은 21을 유지한다. 21도 LTS이고 Boot 4.1 지원 범위 안이다.

## Consequences

| 단점 | 완화책 |
|---|---|
| OSS 지원이 2027-07-31에 끝난다. 그 전에 Boot 4.2 + Cloud 2026.0으로 올려야 한다 | 업그레이드를 Phase 9(운영) 전 필수 작업으로 둔다. 버전은 frmk 부모 POM 한 곳에서만 관리해 한 번에 올린다 |
| 서비스마다 버전이 달라질 수 있다 | 서비스는 frmk 부모 POM의 BOM(Spring Boot, Spring Cloud)을 상속하고 버전을 직접 쓰지 않는다. Maven Enforcer로 빌드에서 검사한다(Phase 3) |
| Boot 4(Framework 7)는 Boot 3과 API가 다르다(Jackson 3, Servlet 6.1, 3.x deprecated API 제거). workspace(Boot 3) 코드를 그대로 옮기면 깨진다 | workspace 코드는 구조만 참고하고, skill 템플릿은 Boot 4 API로 작성한다. frmk 첫 빌드에서 라이브러리 호환을 확인한다. MyBatis는 Boot 4.1을 지원하는 `mybatis-spring-boot-starter` 4.1.x를 쓴다(2026-12-15 frmk 골격 빌드에서 4.1.0 확인) |
| Java 21은 최신 LTS(25)보다 지원 기간이 짧다 | Java 업그레이드는 Boot 업그레이드와 별도로 판단하고, 필요하면 새 ADR로 남긴다 |
