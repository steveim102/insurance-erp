# 0004. 인증 방식

- 상태: 승인됨
- 일자: 2026-12-07

## Context

- 원본 aplus-world는 `frmk-web`에 Security + JWT가 내장되어 모든 앱이 인증 로직을 갖고 있다. 인증 정책을 바꾸면 전 서비스를 재배포해야 한다(기획서 §1).
- insurance-erp는 인증을 auth-service로 분리한다(기획서 §5.1). auth-service가 토큰을 **어떤 방식으로 발급할지** 결정해야 한다.

## Decision

**Spring Authorization Server(OAuth2/OIDC)로 auth-service를 구축한다.**

1. **SSO 확장**: 실무 aplus-world처럼 여러 시스템을 한 번의 로그인으로 쓰는 구조로 넓히기 쉽다. OIDC는 SSO의 표준 프로토콜이다.

토큰 검증은 기획서 §5.1 방향대로 gateway가 맡고, 도메인 서비스는 gateway가 전달한 사용자 정보만 신뢰한다.

## 검토한 대안

- **자체 JWT 발급**: 로그인 API에서 직접 JWT를 만들어 단순하고 빠르지만, 토큰 갱신·폐기·SSO를 직접 만들어야 해 채택하지 않았다.

## Consequences

| 단점 | 완화책 |
|---|---|
| 개념과 설정이 많다 (OAuth2 흐름, 클라이언트 등록, 서명 키 관리) | **최소 흐름부터**: 처음에는 grant type 하나(로그인 → 토큰 발급)만 구현하고, SSO는 나중에 추가한다 |
| | **AI 에이전트 활용**: 새 서비스를 인증에 연동하는 절차를 skill로 만들어, 개발자가 따라 하기만 하면 되게 한다 |
| auth-service가 멈추면 새로 로그인할 수 없다 | gateway는 auth-service의 공개키(JWKS)로 토큰을 직접 검증하므로, 이미 발급된 토큰은 만료 전까지 계속 쓸 수 있다 |
| 토큰 서명 키가 유출되면 누구나 토큰을 만들 수 있다 | 서명 키는 Git·Config Server에 넣지 않고 서버 환경변수나 Docker secrets로만 주입한다 (ADR 0003, 기획서 원칙 6) |

- 도메인 서비스가 gateway를 거치지 않고 직접 호출되면 사용자 정보를 위조할 수 있다. 도메인 서비스는 내부 네트워크에서만 접근 가능하게 둔다(상세는 아키텍처 설계에서).
