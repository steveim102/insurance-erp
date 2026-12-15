# insurance-erp

보험 ERP를 MSA로 재구축하면서, 개발자가 컨벤션을 지키게 만드는 AI 에이전트(skill·agent·hook·MCP)를 함께 구축하는 프로젝트다.

- 목적: 컨벤션 준수 → 품질(1) + 생산성(2). 보험은 계산 오류가 곧 사고다.
- 목표는 **운용 가능한 완제품**이다. 데모·학습용 코드가 아니라 실제 운영에 올릴 수 있는 수준으로 만든다. 상세: `docs/00-overview.md` §2, §8(Definition of Done)

## 폴더 구조

| 폴더 | 역할 |
|---|---|
| `docs/` | 설계 문서. **단일 진실 공급원(SSOT)** |
| `frmk/` | 공통 라이브러리 (core / web / data / event / batch, ADR 0007) |
| `platform/` | gateway, auth-service, config, discovery |
| `services/` | 도메인 서비스 (서비스마다 하위 폴더) |
| `batch/` | 중앙 scheduler + 도메인별 worker |
| `ai/` | 런타임 AI 기능 (Agent SDK) |
| `mcp/` | MCP 서버 |
| `infra/` | Docker Compose, CI, 운영 설정 |
| `tools/checks/` | 컨벤션 검사 스크립트 (hook·CI 공용) |
| `.claude/` | skills / agents / hooks 설정 |

## 문서 지도

작업 전 관련 문서를 먼저 읽는다. 문서와 코드가 다르면 문서가 기준이다.

| 주제 | 문서 |
|---|---|
| 기획·로드맵 | `docs/00-overview.md` |
| 서비스 경계·통신·데이터 | `docs/01-architecture/` |
| 규칙 강제 (hook·build·skill) | `docs/02-agent-framework/enforcement.md` |
| 코드·API·DB·이벤트·Git 컨벤션 | `docs/03-conventions/` |
| 아키텍처 결정 | `docs/adr/` |
| 개발 환경 설정 | `docs/guides/dev-setup.md` |
| Phase별 회고 | `docs/retro/` |

하위 폴더에도 `CLAUDE.md`가 있다. 그 폴더의 파일을 다룰 때 함께 적용한다 (예: `services/CLAUDE.md`).

## 작업 방식

- 한국어로 응답한다.
- 진행 방식: 핵심 개념과 선택지 제시 → **사용자가 결정** → Claude가 작성 → 결과와 핵심 개념 보고.
- 한 번에 한 단계씩 진행하고, 사용자 확인 후 다음 단계로 넘어간다.
- 완성 기준은 `docs/00-overview.md` §8 Definition of Done을 따른다. 임시 코드·TODO를 남긴 채 완료로 보고하지 않는다.
- 새 결정은 `docs/`(ADR 또는 설계 문서)에 남긴다.

## 공통 금지 규칙

전 영역에 적용한다. 위반은 hook 또는 build가 막는다.

- 금액·요율에 `double`/`float` 금지 → `BigDecimal`만 쓴다.
- 반올림 시 `RoundingMode` 생략 금지.
- 금액 계산 메서드는 단위 테스트 없이 커밋하지 않는다.
- 시크릿(토큰·비밀번호·키)을 파일에 쓰지 않는다 → 환경변수 / Docker secrets만 쓴다.
- 이미 커밋한 Flyway migration 파일은 수정하지 않는다 → 새 버전 파일을 만든다. 롤백도 되돌리는 SQL을 새 버전 파일로 만든다 (`docs/03-conventions/db.md` §1.2).
- 다른 서비스의 테이블·코드를 직접 참조하지 않는다 → API 또는 이벤트를 쓴다.
- 커밋 메시지는 `type(scope): 한국어 제목` 형식으로 쓴다. 제목은 무엇을, 본문은 왜를 쓴다 (`docs/03-conventions/git.md`).

## 빌드·테스트

(Phase 3 이후 작성)
