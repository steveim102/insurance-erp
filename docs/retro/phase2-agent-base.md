# Phase 2 회고: 에이전트 기반

- 기간: 2026-12-11 ~ 2026-12-14
- 산출물: 저장소 골격, `.claude/`(settings, agent, skill), `.githooks/`, `tools/checks/`, 루트·`services/` `CLAUDE.md`, `docs/02-agent-framework/components/`, `docs/guides/dev-setup.md`

## 1. 결정

| 주제 | 결정 | 근거 |
|---|---|---|
| hook 구조 | 검사 스크립트 하나를 Claude Code hook과 Git hook이 함께 호출 | `enforcement.md` §2 |
| 검사 스크립트 언어 | Python 3.9, 표준 라이브러리만 | `enforcement.md` §6 |
| 기본 검사 | 시크릿(S01·S02), 텍스트 포맷(F01~F05), 커밋 메시지(C01~C04) | `enforcement.md` §3.1 |
| 줄바꿈 | 저장소는 LF, `.gitattributes`로 강제 | `git.md` §5 |
| CLAUDE.md 계층 | 루트는 공통 금지 규칙, 영역 폴더별 `CLAUDE.md`는 지시로만 강제하는 규칙 | `enforcement.md` §4.1 |
| 리뷰 agent | 판단이 필요한 규칙은 `convention-reviewer`, 필요할 때 호출 | `enforcement.md` §5 |
| 읽기 전용 agent 제한 | agent의 Bash 명령을 PreToolUse hook(A01)이 허용 목록으로 검사 | `enforcement.md` §5.1 |
| ADR 작성 | `adr-write` skill, 연결 문서 체크리스트 포함 | `enforcement.md` §7 |
| 구성요소 문서 | skill·agent·hook마다 사용법·검증 기록·실패 이력 문서 | `components/README.md` |
| 커밋 본문 | 이유가 제목으로 드러나지 않으면 필수, reviewer가 확인 | `git.md` §4 규칙 5 |

## 2. 문제와 실패

| 문제 | 원인 | 결과·대응 |
|---|---|---|
| UTF-16으로 저장된 `README.md`가 모든 검사를 건너뛰고 커밋됨 | PowerShell 5.1의 `>`가 UTF-16으로 저장하고, 검사가 NUL 바이트 파일을 바이너리로 보고 건너뜀 | F01·F02 추가, 바이트 규칙을 바이너리 판정보다 먼저 실행(`ad99d2b`) |
| A01 오탐 2건: `git -C <경로>`, `check.py` 절대경로 실행이 차단됨 | 명령을 문자열로만 비교함. subagent는 작업 폴더가 바뀔 수 있어 경로를 붙여 실행함 | `-C` 건너뛰기(`f0acf8a`), 이 저장소 `check.py`와 같은 파일이면 허용(`00fdc15`) |
| `convention-reviewer` 정의 결함 4건(대상 우선순위, 문서 매핑, H03과 역할 중복, 하위 `CLAUDE.md` 미참조) | 첫 정의를 코드 변경만 가정하고 작성함 | 첫 리뷰에서 자기 자신을 리뷰해 발견·수정 |
| 커밋 5개가 본문 없이 들어감 | `git.md`가 본문을 "(선택)"과 "왜를 쓴다"로 서로 다르게 적음 | 조건부 필수로 통일(`92193e3`) |
| `services/CLAUDE.md`에 build가 강제할 `Base*` 규칙을 넣음 | §4.1 표를 확인하지 않고 작성 | 리뷰에서 발견·삭제(`3937641`) |
| 결정을 쓴 문서와 연결 문서가 어긋남(설계 근거 위치, hook matcher 범위 등 5건) | 문서를 한 곳만 고침 | 2026-12-14 컨벤션 리뷰에서 발견·정정 |

## 3. 개선점

- **오탐은 실제 사용에서 나온다.** A01 오탐 2건 모두 단위 테스트가 아니라 reviewer 실사용에서 발견했다. 새 hook은 실제 작업에 한 번 써 본 뒤 완료로 본다(DoD §8 "실제 작업에 1회 이상 사용").
- **새 agent는 첫 리뷰 대상을 자기 자신으로 한다.** 정의 결함 4건이 첫 실행에서 모두 나왔다.
- **Phase 종료 전에 `convention-reviewer`로 전체 변경을 리뷰한다.** 2026-12-14 리뷰에서 지적 10건(문서 간 불일치, 규칙 모순, A01 오탐)을 이 방법으로 찾았다.
- **지시문만으로는 지켜지지 않는다.** reviewer의 "읽기 명령만"은 A01 hook으로, "본문에 왜"는 reviewer로 옮겼다. 규칙을 쓸 때 강제 수단을 함께 정한다.

## 4. 남은 한계

| 한계 | 대응 시점 |
|---|---|
| Python이나 `core.hooksPath`가 없으면 hook이 조용히 꺼짐 | 지금은 `guides/dev-setup.md`. Phase 3에서 Maven 빌드가 `core.hooksPath`를 자동 설정 |
| `--no-verify`로 hook 우회 가능 | Phase 3 build, Phase 9 CI |
| BOM 없는 UTF-16은 F01이 잡지 못함 | 발생하면 재검토 (`components/checks-hook.md`) |
| 업무 규칙 검사(H01~H13)는 아직 없음 | 대상 코드가 생기는 Phase에서 추가 |

## 5. Phase 3에 넘길 일

- `frmk/CLAUDE.md` 작성(`Base*` 접두어 등, `enforcement.md` §4.1 표).
- build 강제: ArchUnit, Spotless, Maven Enforcer, `core.hooksPath` 자동 설정(`enforcement.md` §4).
- `guides/dev-setup.md`에 JDK 21·Maven 추가, 루트 `CLAUDE.md` "빌드·테스트" 절 작성.
- 업무 규칙 hook(H01~H13) 중 Phase 3에서 만들 범위를 정한다. 금액 규칙(H01·H02)은 frmk에 금액 코드가 생기면 대상이 된다.

## 6. 배운 점

<!-- 직접 작성: 이번 단계에서 이해한 핵심 개념, 헷갈린 점 -->
