# 0003. 서비스 디스커버리와 설정 관리

- 상태: 승인됨
- 일자: 2026-12-07

## Context

- 운영 환경은 **Rocky Linux 서버 여러 대 + Docker**(온프레미스)다. K8s와 클라우드(AWS)는 쓰지 않는다.
- 서비스들이 서로의 주소를 찾는 방법(디스커버리)과 설정값을 받는 방법(설정 관리)을 정해야 한다.

## Decision

**Spring Cloud를 사용한다.** 디스커버리는 Eureka, 설정 관리는 Config Server(설정 저장소는 Git).

1. **운영 서버가 여러 대**: Docker 네트워크 DNS는 서버 한 대 안에서만 동작한다. 여러 서버에 흩어진 서비스를 찾으려면 Eureka 같은 레지스트리가 필요하다.
2. **설정의 단일 원본**: 여러 서버에 흩어진 서비스의 설정을 Config Server 한 곳(Git)에서 관리한다.

로컬 환경은 Docker Compose + 환경변수로 단순하게 운영한다. `local` 프로필에서는 Eureka·Config Server 연결을 끄고, Docker 네트워크 DNS(서비스 이름)로 호출한다.

## 검토한 대안

- **K8s 네이티브 (Service, ConfigMap)**: 업계 표준이라 처음에 골랐으나, 운영 환경에 K8s가 없어 채택하지 않았다.
- **Docker 네이티브 (Docker 네트워크 DNS + 환경변수)**: 로컬과 운영이 같은 방식이고 운영할 서버가 없지만, 서버 여러 대를 넘어 서비스를 찾을 수 없어 채택하지 않았다.
- **AWS 네이티브 (ECS Service Connect, Parameter Store)**: 운영 환경에서 AWS를 제외해 채택하지 않았다.

## Consequences

| 단점 | 완화책 |
|---|---|
| Eureka·Config Server가 멈추면 서비스가 서로를 못 찾고 설정을 못 받는다 (SPOF) | **캐시**: 서비스는 마지막으로 받은 주소 목록과 설정을 기억해, 잠깐 멈춰도 계속 동작한다 (Spring Cloud 기본 동작) |
| | **설정 원본은 Git**: Config Server가 죽어도 설정은 Git에 남아 금방 복구할 수 있다 |
| Eureka·Config Server를 직접 운영해야 한다 | 플랫폼 서비스(gateway, auth-service)와 함께 배포·모니터링 대상에 포함한다 |
| 로컬(DNS + 환경변수)과 운영(Eureka + Config Server)의 방식이 달라, 로컬에서는 되고 운영에서는 안 되는 문제가 생길 수 있다 | 설정 키 이름을 로컬과 운영에서 같게 유지하고, 운영과 같은 구성을 띄워보는 통합 테스트 프로필을 둔다 |
| 설정 저장소(Git)에 비밀번호가 들어가면 유출된다 | 시크릿은 Git에 넣지 않고 서버 환경변수나 Docker secrets로만 주입한다 (기획서 원칙 6) |

- 이중화(Eureka·Config Server를 2대 이상)는 지금은 하지 않는다. 장애 영향이 커지면 새 ADR로 추가한다.
