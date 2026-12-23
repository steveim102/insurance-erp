# insurance-erp 기획서 (Overview)

> 문서 버전: v0.13 · 작성일: 2026-11-16 · 수정일: 2026-12-23 · 작성: AA
> 상태: 🟢 확정

---

## 1. 배경

보험사 차세대 ERP(`aplus-world`)는 현재 `C:\devs\workspace`에서 실무로 개발되고 있다.
이 스터디 프로젝트는 원본과 구분하기 위해 **`insurance-erp`** 라는 이름을 사용한다. 이 문서에서 `aplus-world`는 원본(실무 workspace)을 가리킨다.
as-is 레거시 `gaplus-u2l`(Spring MVC + iBATIS)을 to-be(Java 21 / Spring Boot 3 / MyBatis / PostgreSQL)로 마이그레이션하는 중이다.

실무를 진행하며 다음 한계가 드러났다.

| 구분 | 현상 | 영향 |
|---|---|---|
| 아키텍처 | 모듈형 모놀리스(`biz` + `boot-erp`)와 위성 서비스 10여 개가 혼재 | 도메인 간 결합, 배포 단위가 큼 |
| 인증 | `frmk-web`에 Security + JWT가 내장되어 모든 앱이 인증 로직을 보유 | 인증 정책 변경 시 전 서비스 재배포 |
| 배치 | `frmk-batch`, `boot-batch`, `quartz`, `batchagent`, `sample-batch` 5곳에 분산 | 실행/이력/재처리 관리가 일관되지 않음 |
| AI 활용 | 거대한 `CLAUDE.md` 1개, 커맨드 1개(`api-create`), 일회성 Python/PS 스크립트 다수 | 컨벤션을 "읽어주기"만 하고 **강제·재사용되지 않음** |
| as-is 분석 | `world-mcp` Phase 1~4 완료, Phase 5~6(마이그레이션·자동화)은 계획만 존재 | 분석 → 구현 사이가 수작업 |
| 문서 | 노션, PPT, md, 스크립트로 분산 | 단일 진실 공급원(SSOT) 부재 |
| 보안 | 설정 파일에 토큰 평문 저장 사례 | 유출 위험 |

## 2. 목적

나는 AA로서, 보험 ERP 개발자들이 컨벤션을 준수할 수 있게 해서 품질(1)과 생산성(2)을 높이는 AI 에이전트를 구축한다.

- 품질을 우선하는 이유: 보험은 계산 오류가 곧 사고다.
- 수단은 컨벤션이고, 결과는 품질과 생산성이다. AI 에이전트가 만드는 것은 수단(컨벤션 검사·강제·생성)이고, 성공 여부는 결과로 측정한다.

### 2.1 목표

> **최우선 목표는 G1(AI 에이전트)이다.** 다른 목표와 충돌하면 G1을 우선한다.

| # | 목표 | 성공 기준 |
|---|---|---|
| G1 | **AI 에이전트** | 금액 계산 테스트 누락 건수 0건 / 엔티티~API 뼈대 생성 시간 30→15분 (§2.3) |
| G2 | **ERP 아키텍처**: AI 에이전트를 검증하는 대상 | AI 에이전트로 서비스 1개(vertical slice) 구축 |
| G3 | **완성도**: 데모가 아닌 실사용 수준 | 섹션 8의 Definition of Done 충족 |
| G4 | **원본 대비 개선**: workspace의 한계(섹션 1) 해소 | 각 한계 항목에 대응 산출물 존재 |

### 2.2 비목표 (Non-goals)

- 실무 workspace 코드 수정 또는 운영 반영 (참고만 함)
- 프론트엔드(`aplus-world-ui`, MyBuilder 화면) 재구축. API 테스트는 `.http`로 대체
- 전 도메인 기능 100% 이관. **대표 도메인 1개를 끝까지(vertical slice)** 완성한 뒤 확장
- 실데이터 사용. 샘플·가명 데이터만 사용
- 클라우드(AWS)·K8s 배포. 운영은 Rocky Linux 서버 + Docker로 한다 (ADR 0003)

### 2.3 성공 기준 측정

| 결과 | 지표 | 목표값 | 측정 방법 |
|---|---|---|---|
| 품질(1) | 금액 계산 테스트 누락 건수 | 0건 | 커밋 전 hook(1차) + 빌드(최종). hook은 우회될 수 있으므로 빌드를 최종 방어선으로 둔다(심층 방어) |
| 생산성(2) | 엔티티~API 뼈대(Entity, DTO, Mapper, Controller) 생성 시간 | 30분 → 15분 이하 (50% 단축) | 같은 엔티티로 직접 작성 시간과 skill 사용 시간을 비교 |

- 생산성 베이스라인 30분은 추정값이다. skill을 만들기 전에 직접 작성하며 실측한다(Phase 5).
- 생산성 지표로 뼈대 생성 시간을 고른 이유: 가장오래걸리는 작업이므로

### 2.4 대상 사용자 (페르소나)

| 항목 | 내용 |
|---|---|
| 페르소나 | 기존 팀 개발자. 보험 도메인은 알지만 컨벤션을 습관적으로 어긴다 |
| 문제 | 몰라서가 아니라 알면서 어기므로 문서·교육으로는 해결되지 않고, 리뷰에서 지적해도 반복된다 |
| 설계 원칙 | 문서가 아니라 도구로 강제하고, 일찍 막는다. 계산 관련 컨벤션 위반은 경고가 아니라 차단한다 |

## 3. 원칙

0. **운용 가능한 완제품**: 데모·학습용이 아니라 실제 운영에 올릴 수 있는 수준으로 만든다. 결정은 내가 하고, 작성은 Claude가 한다. (섹션 3.1 참고)
1. **참고하되 새로 쓴다**: workspace 코드는 복사하지 않고 설계 의도만 가져온다.
2. **순차 진행, 단계별 승인**: 기획 → 설계 → 구현. 각 산출물은 확인 후 다음 단계로 넘어간다.
3. **수작업 1회 → Skill화**: 처음 하는 작업은 직접 수행하며 절차를 관찰하고, 반복되면 skill/agent로 만든다. 추측으로 skill을 먼저 만들지 않는다.
4. **결정적인 것은 Hook, 판단이 필요한 것은 Agent**: 포맷·금지 패턴·시크릿은 hook으로 강제하고, 설계 적합성은 리뷰 agent가 판단한다.
5. **docs/가 SSOT**: 모든 결정은 마크다운으로 남긴다(ADR). 노션/PPT는 파생물이다.
6. **보안 기본값**: 시크릿은 환경변수/secret store로만 관리하고, 저장소에 커밋하지 않는다.
7. **작게 끝까지**: 넓게 펼치기보다 하나를 운영 가능한 수준까지 완성한다.

### 3.1 진행 방식

모든 단계(문서, skill, agent, hook, 코드)는 아래 사이클로 진행한다.

| 순서 | 단계 | 누가 | 내용 |
|---|---|---|---|
| 1 | **개념·선택지** | Claude | 이번 단계의 핵심 개념과 설계 대안 2~3개, 트레이드오프, 추천안 |
| 2 | **결정** | 나 | 선택지 중 하나를 고르고, 핵심 키워드·조건을 준다 |
| 3 | **작성** | Claude | 결정대로 문서/코드/skill을 작성한다 |
| 4 | **보고** | Claude | 작성한 내용, 기억할 핵심 개념, 다음 질문을 짧게 보고한다 |
| 5 | **검증** | Claude → 나 | 실제로 실행해 동작을 확인하고, 결과를 내가 승인한다 |
| 6 | **정리** | Claude | Phase가 끝나면 결정·문제·개선점을 `docs/retro/`에 기록한다 |

- 한 번에 한 단계씩 진행한다. 내가 승인해야 다음 단계로 넘어간다.
- 완료 기준은 섹션 8(Definition of Done)이다. 임시 코드나 TODO를 남긴 상태는 완료가 아니다.

## 4. 범위

### 4.1 참고 자산

| 위치 | 자산 | 활용 |
|---|---|---|
| `C:\devs\workspace\aplus-world-frmk` | 공통 프레임워크(core/web/batch), 인증·EAI·Redis 설계 문서 | frmk 재설계 참고 |
| `C:\devs\workspace\aplus-world` | 업무 코드, **상세 코드 컨벤션(CLAUDE.md)** | 컨벤션 → skill/hook 변환 원천 |
| `C:\devs\workspace\aplus-world-{gateway,quartz,batchagent,edoc,reporting,...}` | 위성 서비스 | gateway·batch 설계 참고 |
| `C:\devs\workspace\exERD` | ERD, 표준 도메인/용어 사전 | DB 설계 표준 |
| `C:\mcp\world-mcp` | as-is 분석 MCP 서버(TypeScript) | MCP v2 재설계 출발점 |
| `C:\mcp\{auth,approval,msg,attachfile,cicd,userchange}` | 기능별 설계 문서·DDL | 도메인 설계 샘플 |
| `C:\mcp\dictionary`, `C:\mcp\diagram` | 표준 사전, 아키텍처 다이어그램 | 표준·아키텍처 참고 |
| `C:\mcp\업무지침_업로드` | 내부 규정 PDF | 런타임 AI(RAG) 후보 데이터 |

### 4.2 구축 범위

| 영역 | 포함 | 우선순위 |
|---|---|---|
| 공통 프레임워크 `frmk` | core / web / data / event / batch 라이브러리 (ADR 0007) | P0 |
| 플랫폼 | gateway, auth-service, 설정/디스커버리 | P0 |
| 도메인 서비스 | organization(첫 번째) → common → accounting → commission → contract | P1 → P2 |
| 배치 | batch-scheduler, batch-worker | P1 |
| AI 에이전트 (개발) | CLAUDE.md 계층, skills, subagents, hooks, MCP | P0 (전 단계에 걸쳐 점진 구축) |
| 런타임 AI | Agent SDK 기반 ERP 내장 기능 | P2 |
| 운영 | 로컬 컨테이너 환경, CI, 관측성, Rocky Linux 서버 Docker 배포 | P1 |

## 5. 목표 아키텍처 (개념)

> 세부 기술 선택은 설계 단계(`docs/01-architecture/`)에서 ADR로 확정한다.

```
                    ┌───────────────── gateway ─────────────────┐
     Client ───────▶│  라우팅 · 토큰 검증 · Rate limit · 로깅       │
                    └──────┬────────────────────────┬───────────┘
                           │                        │
             ┌─────────────▼──────┐   ┌─────────────▼────────────────────────┐
             │   auth-service     │   │          도메인 서비스                 │
             │ 로그인·토큰·SSO·권한 │   │ organization · common · accounting   │
             └────────────────────┘   │ commission · contract                │
                                      └─────────────▲────────────────────────┘
                                                    │  REST / 이벤트
             ┌────────────────────┐   ┌─────────────┴──────┐
             │  batch-scheduler   │──▶│   batch-worker     │
             │ Quartz·이력·재실행    │   │ Spring Batch Jobs  │
             └────────────────────┘   └────────────────────┘

             ┌────────────────────┐
             │   ai-agent (P2)    │  Agent SDK 기반 업무 AI 기능
             └────────────────────┘

  공통: frmk(core/web/data/event/batch 라이브러리) · config · observability · 서비스별 DB(스키마)
```

### 5.1 핵심 결정 방향

| 주제 | 방향 | 확정 시점 |
|---|---|---|
| **인증 분리** | auth-service가 토큰을 발급하고, gateway가 검증한다. 도메인 서비스는 전달된 사용자 컨텍스트만 신뢰. auth-service는 Spring Authorization Server | ✅ ADR 0004 |
| **배치 분리** | 스케줄러(중앙 1개)와 실행(worker)을 분리. worker는 도메인별로 둔다 | ✅ ADR 0002 |
| 데이터 소유 | PostgreSQL 1대 + 서비스별 스키마·계정 분리, 타 서비스 테이블 직접 조인 금지 | ✅ `01-architecture/data.md` |
| 서비스 간 통신 | 동기는 REST(화면 즉시 응답), 비동기는 이벤트(사본 갱신·배치). 브로커는 Kafka. 발행은 outbox 폴링, 수신 실패는 DLT | ✅ ADR 0005·0008, `01-architecture/communication.md` |
| 저장소 구조 | 모노레포 (AI 에이전트 설정 공유, frmk 멀티모듈, 서비스 간 작업 PR 1개) | ✅ ADR 0001 |

### 5.2 기술 스택 (초안)

| 영역 | 후보 | 비고 |
|---|---|---|
| 언어/런타임 | Java 21 | ADR 0006 |
| 프레임워크 | Spring Boot 4.1.x, Spring Cloud 2025.1.x (Gateway 등) | ADR 0006. OSS 지원 2027-07-31까지, 그 전에 Boot 4.2 + Cloud 2026.0으로 업그레이드 |
| 영속성 | MyBatis (XML), PostgreSQL | workspace 컨벤션 계승 |
| 인증 | Spring Authorization Server (OAuth2/OIDC), gateway에서 JWT 검증 | ADR 0004 |
| 배치 | Spring Batch, Quartz | ADR 대상 |
| 캐시/메시징 | Redis, Kafka (KRaft) | 메시징은 ADR 0005, 발행·수신 방식은 ADR 0008, 캐시는 ADR 대상 |
| 빌드 | Maven (멀티모듈) | workspace와 동일. 부모 POM `frmk/frmk-parent` (ADR 0007) |
| 로컬 환경 | Docker Compose + 환경변수 | ADR 0003 |
| 운영 환경 | Rocky Linux 서버 여러 대 + Docker | ADR 0003 |
| 디스커버리/설정 | Spring Cloud Eureka, Config Server (Git) | ADR 0003 |
| AI 개발 | Claude Code (skills, subagents, hooks, MCP) | |
| AI 런타임 | Claude Agent SDK / Claude API | |

## 6. AI 에이전트 (개념)

이 프로젝트의 **핵심 구축 대상**이다. 두 축으로 구성한다.

### 6.1 개발 프레임워크 (Claude Code)

| 레이어 | 역할 | 예시 (후보) | 현재 workspace |
|---|---|---|---|
| **L0 Context** | 프로젝트 지식, 계층형 규칙 | 루트 `CLAUDE.md` + 영역별(`services/`·`frmk/`·`batch/`) `CLAUDE.md`(`enforcement.md` §4.1) + `docs/` 링크 | 거대 CLAUDE.md 1개 |
| **L1 Skills** | 반복 작업 절차 | `api-create`, `mapper-xml`, `ddl-create`, `http-test`, `adr-write` | 커맨드 1개 |
| **L2 Subagents** | 역할 분리, 독립 컨텍스트 | `asis-analyst`, `convention-reviewer`, `architecture-reviewer`, `test-writer` | 없음 |
| **L3 Hooks** | 결정적 규칙 강제 | SQL 규칙(소문자, leading comma, `\|\|` 금지), 시크릿 검출, 포맷 | 없음 |
| **L4 MCP** | 외부 지식/도구 연결 | `world-mcp v2` (as-is 분석, 표준 사전, DB 스키마) | world-mcp v1 |
| **L5 Workflow** | 다단계 오케스트레이션 | 기능 파이프라인: 분석 → 설계 → 구현 → 리뷰 → 테스트 | 없음 |

### 6.2 런타임 AI (Agent SDK, P2)

후보 (기획 확정 시 1개 선정):

| 후보 | 설명 | 데이터 |
|---|---|---|
| 업무지침 Q&A | 내부 규정 기반 질의응답 (RAG) | `업무지침_업로드` PDF |
| 배치 장애 분석 | 실패 Job의 로그·이력을 분석해 원인과 재처리 방안 제시 | batch 실행 이력 |
| 자연어 조회 | 권한 범위 내 업무 데이터 질의 | 도메인 API (tool로 노출) |
| 결재 문서 요약 | 결재 상신 문서 요약·검토 포인트 추출 | approval 도메인 |

## 7. 로드맵

각 Phase는 섹션 3.1의 진행 방식을 따르며, 필요한 skill/agent를 그 Phase 안에서 직접 만든다(원칙 3).

| Phase | 내용 | 주요 산출물 | 핵심 개념 (이 단계의 결정에 필요한 이해) | 직접 만들 AI 구성요소 (예상) |
|---|---|---|---|---|
| **0. 기획** | 목표·범위·로드맵 | `00-overview.md` | 프로젝트를 왜, 무엇을, 어떤 순서로 하는지 | — |
| **1. 설계** | MSA 아키텍처, 에이전트 프레임워크, 컨벤션 | `01-architecture/`, `02-agent-framework/`, `03-conventions/`, ADR | 서비스 경계를 나누는 기준, ADR 작성법, Claude Code 구성요소(skill/agent/hook/MCP) 각각의 역할과 차이 | `adr-write` skill (첫 skill) |
| **2. 에이전트 기반** | 저장소 골격, CLAUDE.md 계층, 기본 hook | `.claude/`, 루트 구조 | CLAUDE.md가 로드되는 방식, hook 이벤트와 동작 원리, subagent 정의 방법 | 시크릿/포맷 hook, `convention-reviewer` |
| **3. frmk** | core / web / data / event / batch 공통 라이브러리 (ADR 0007) | `frmk/` | 공통 라이브러리 설계, auto-configuration | `test-writer` |
| **4. 플랫폼** | gateway, auth-service, config | `platform/` | gateway 패턴, 토큰 기반 인증 흐름, 인증 분리 이유 | `architecture-reviewer` |
| **5. 첫 도메인** | organization 서비스 vertical slice | `services/organization` | 서비스 하나의 전 계층, 반복 작업을 skill로 바꾸는 과정 | `api-create`, `mapper-xml`, `ddl-create`, `http-test`, SQL hook |
| **6. 배치** | scheduler + worker, 첫 Job | `batch/` | 스케줄링과 실행 분리, Job 재처리 설계 | `batch-job-create` |
| **7. 확장·이관** | 도메인 확장, as-is 분석 연계 | `services/*`, `mcp/world-mcp-v2` | MCP 서버 구조, 다단계 에이전트 파이프라인 | `asis-analyst`, 기능 파이프라인 workflow |
| **8. 런타임 AI** | 선정된 AI 기능 탑재 | `ai/` | Agent SDK, tool use, RAG | — |
| **9. 운영** | CI, 관측성, 회고 | `infra/`, 회고 문서 | 배포 파이프라인, 분산 추적 | `convention-reviewer` PR 자동 실행 (`enforcement.md` §5). 운영 전 Spring Boot 4.2 업그레이드 (ADR 0006) |

## 8. 완성도 기준 (Definition of Done)

**서비스 단위**
- [ ] 독립 빌드·기동 (Docker Compose로 전체 기동 가능)
- [ ] 단위/통합 테스트 통과, 핵심 로직 테스트 존재
- [ ] `.http` 테스트 파일과 OpenAPI 문서
- [ ] 컨벤션 hook과 리뷰 agent 통과
- [ ] 설계 문서와 관련 ADR 존재

**AI 구성요소 단위** (skill / agent / hook)
- [ ] 목적·입력·출력·사용 예시 문서화
- [ ] 실제 작업에 1회 이상 사용하고 결과 검증
- [ ] 실패 사례와 개선 이력 기록

## 9. 문서 구조 (계획)

```
C:\mywork\insurance-erp\
├── CLAUDE.md                     # (Phase 2) 루트 컨텍스트
├── .claude/                      # (Phase 2~) skills / agents / hooks / settings
├── docs/
│   ├── 00-overview.md            # 기획서 (이 문서)
│   ├── 01-architecture/          # MSA, 서비스 경계, 인증, 배치, 데이터
│   ├── 02-agent-framework/       # AI 개발 프레임워크 설계
│   ├── 03-conventions/           # 코드·API·DB·이벤트·Git 컨벤션 (workspace CLAUDE.md 재구성)
│   ├── adr/                      # 아키텍처 결정 기록
│   ├── guides/                   # 개발 가이드
│   └── retro/                    # Phase별 회고
├── tools/checks/                 # (Phase 2) 컨벤션 검사 스크립트 (hook·CI 공용)
├── frmk/        platform/        services/
├── batch/       ai/              mcp/          infra/
```

## 10. 리스크

| 리스크 | 대응 |
|---|---|
| 범위 과대 (MSA + AI 프레임워크 + 이관) | vertical slice 우선, 도메인 확장은 P2 |
| skill을 과설계해 쓰이지 않음 | 원칙 3 (수작업 1회 후 skill화) |
| as-is(`gaplus-u2l`) 소스 부재 | Phase 7 전까지 확보. 그 전에는 workspace to-be 코드와 world-mcp 문서로 대체 |
| MSA 복잡도로 인한 개발 정체 | 로컬은 Docker Compose 단일 환경 |
| 원본 자산의 민감정보 혼입 | 참고 시 시크릿·개인정보를 복사하지 않음, 시크릿 hook으로 차단 |

## 11. 미결 사항

| # | 항목 | 결정 시점 |
|---|---|---|
| Q1 | ~~저장소 구조: 모노레포 vs 멀티레포~~ → **결정: 모노레포** (ADR 0001) | 2026-12-07 결정 |
| Q2 | ~~배치 worker: 중앙 1개 vs 도메인별~~ → **결정: 도메인별** (ADR 0002) | 2026-12-07 결정 |
| Q3 | ~~서비스 디스커버리/설정: Spring Cloud vs K8s 네이티브 vs AWS 네이티브~~ → **결정: Spring Cloud** (ADR 0003) | 2026-12-07 결정 |
| Q4 | ~~인증: 자체 JWT vs Spring Authorization Server~~ → **결정: Spring Authorization Server** (ADR 0004) | 2026-12-07 결정 |
| Q5 | 런타임 AI 첫 기능 선정 | Phase 7 이전 |
| Q6 | as-is `gaplus-u2l` 소스 위치 | Phase 7 이전 |
| Q7 | ~~AWS 범위: 실제 배포까지 vs 설계·IaC까지~~ → **폐기**: 운영 환경에서 AWS 제외 (ADR 0003) | 2026-12-07 폐기 |

---

### 변경 이력

| 버전 | 일자 | 내용 |
|---|---|---|
| v0.1 | 2026-11-16 | 초안 작성 |
| v0.2 | 2026-11-16 | 스터디 최우선 원칙, 학습 진행 방식(3.1), Phase별 학습 목표 추가 |
| v0.3 | 2026-11-16 | 프로젝트명 insurance-erp로 변경 |
| v0.4 | 2026-12-07 | 목적 재정의(AI 에이전트 구축, 품질 > 생산성), 목표 우선순위 변경(AI 에이전트 최우선, ERP는 검증 대상), 성공 기준 측정(2.3)·페르소나(2.4) 추가, AWS 배포 환경 추가, 용어 "AI 에이전트"로 통일, Q3 선택지 확장, Q7 결정(AWS는 설계·IaC까지) |
| v0.5 | 2026-12-07 | Q1 결정(모노레포, ADR 0001), Q2 결정(도메인별 worker, ADR 0002) |
| v0.6 | 2026-12-07 | 운영 환경을 Rocky Linux 서버 + Docker로 변경하고 AWS 제외, Q3 결정(Spring Cloud, ADR 0003), Q7 폐기 |
| v0.7 | 2026-12-07 | Q4 결정(Spring Authorization Server, ADR 0004). Phase 1 미결 사항(Q1~Q4) 완료 |
| v0.8 | 2026-12-08 | 서비스 경계·통신 설계 문서 작성(`01-architecture/`), 메시지 브로커 Kafka 결정(ADR 0005), 데이터 저장 구조 결정(`data.md`) |
| v0.9 | 2026-12-11 | 목표를 학습에서 운용 가능한 완제품으로 변경(원칙 0, 3.1 진행 방식, 로드맵 표 칸 이름). 검사 스크립트 언어 결정(Python 3.9, `enforcement.md` §6), Git 커밋 메시지 컨벤션(`03-conventions/git.md`), `convention-reviewer` subagent(`enforcement.md` §5) |
| v0.10 | 2026-12-11 | 런타임 기준 버전 결정(Java 21, Spring Boot 4.1.x, Spring Cloud 2025.1.x, ADR 0006) |
| v0.11 | 2026-12-14 | CLAUDE.md 계층 결정(루트 + 영역별, `enforcement.md` §4.1)과 AI 구성요소 문서(`02-agent-framework/components/`) 이력 추가, L0 설명을 영역별 `CLAUDE.md`로 정정, 업그레이드 대상에 Spring Cloud 2026.0 명시 |
| v0.12 | 2026-12-15 | frmk 모듈 구성(core/web/data/event/batch)과 부모 POM 위치(`frmk/frmk-parent`) 결정(ADR 0007) |
| v0.13 | 2026-12-23 | 이벤트 발행·수신 방식 결정(outbox 폴링 + advisory lock, 재시도 후 DLT, 테이블은 서비스 migration, ADR 0008) |
