# 규칙 강제 설계 (Enforcement)

- 상태: 초안
- 일자: 2026-12-11
- 관련: `03-conventions/*.md` (강제 수단 칸), `00-overview.md` §6.1

> `03-conventions/`의 **강제 수단** 칸을 구현 단위로 정리한다. 이 문서의 목록이 Phase 2 이후의 작업 목록이다.
> 구성요소별 사용법·검증 기록·실패 이력은 `components/`에 있다(`components/README.md`).

## 1. 강제 수단 4단계

| 수단 | 언제 | 사람이 직접 고친 코드도 잡는가 | 우회 가능 |
|---|---|---|---|
| **build** | CI·로컬 빌드 | ✓ | ✗ (최종 방어선) |
| **hook** | 편집 시 / 커밋 시 | ✓ (git hook) | △ (`--no-verify`) |
| **skill** | 코드 생성 시 | ✗ (AI 사용 시만) | - |
| **CLAUDE.md** | AI가 읽을 때 | ✗ | - |

- 원칙: **틀리면 사고가 나는 규칙은 build까지 둔다.** hook은 빨리 알려 주는 장치이고, build는 우회할 수 없는 장치다.

## 2. hook 구조

**결정: 검사 스크립트는 하나만 만들고, Claude Code hook과 Git pre-commit hook이 같은 스크립트를 호출한다.**

- 이유: 페르소나("도메인은 알지만 컨벤션을 무시하는 개발자")는 AI 없이 직접 고치고 커밋할 수 있다. Claude Code hook만 두면 이 경로를 막지 못한다.
- 규칙이 한곳에만 있으므로, 두 hook의 검사 결과가 달라지지 않는다.

```
           ┌─ Claude Code hook (PostToolUse: Edit|Write)  → 수정한 파일 1개
검사 스크립트 ┤
           └─ Git pre-commit (core.hooksPath)            → staged 파일 전체
```

| 항목 | Claude Code hook | Git pre-commit |
|---|---|---|
| 실행 시점 | AI가 파일을 수정한 직후 | `git commit` 직전 |
| 검사 대상 | 수정한 파일 | staged 파일 |
| 차단 방법 | exit 2 → AI에게 오류를 보여 주고 다시 고치게 함 | exit 1 이상 → 커밋 실패 |
| 배포 | `.claude/settings.json` (저장소에 포함) | `git config core.hooksPath .githooks` (clone 후 1회) |

- 주의: `.git/hooks/`는 저장소에 올라가지 않는다. 그래서 hook 파일은 `.githooks/`에 두고 `core.hooksPath`로 연결한다. 연결을 잊는 경우는 build가 잡는다.
- `core.hooksPath` 자동 설정:
  - Claude Code `SessionStart` hook이 세션 시작 시 설정한다 (Phase 2, `.claude/settings.json`).
  - Maven 빌드 시 설정한다 (Phase 3, §4.2). Claude를 쓰지 않는 개발자도 첫 빌드 후 적용된다.
- 두 hook 모두 `tools/checks/run.sh`를 거친다. `run.sh`는 Python 3.9 이상(`python3` → `python` 순)을 찾고, 없으면 경고 후 통과시킨다(build가 최종 방어선).
- 결과는 **차단**(error)과 **경고**(warn) 두 종류다. 경고는 메시지만 출력하고 통과시킨다.

## 3. hook 검사 목록

| ID | 검사 | 출처 | 시점 | 결과 | build 중복 |
|---|---|---|---|---|---|
| H01 | 금액·요율 필드에 `double`/`float` 사용 | code §금액 1 | 편집·커밋 | 차단 | ✓ ArchUnit |
| H02 | `setScale`/`divide`에 `RoundingMode` 누락 | code §금액 2 | 편집·커밋 | 차단 | |
| H03 | 금액 계산 메서드(`@MoneyCalc`, `code.md` §4)의 단위 테스트 누락 | code §금액 3 | 커밋 | 차단 | ✓ |
| H04 | migration 파일 이름 `V{yyyyMMddHHmm}__{snake}.sql` | db 1 | 편집·커밋 | 차단 | |
| H05 | 이미 커밋한 migration 파일 수정 | db 2 | 커밋 | 차단 | ✓ `flyway validate` |
| H06 | SQL에 스키마 이름 사용 | db 4 | 편집·커밋 | 차단 | |
| H07 | 금액 컬럼에 `real`/`double precision` 사용 | db 타입 2 | 편집·커밋 | 차단 | |
| H08 | 테이블·컬럼 `comment on` 누락 | db 타입 4 | 편집·커밋 | 경고 | |
| H09 | 업무 코드가 `t_ext_*` 테이블에 쓰기 | db 복사 테이블 | 편집·커밋 | 경고 | |
| H10 | URL 패턴 `/{service}/{feature}/{resource}` | api URL | 편집·커밋 | 차단 | |
| H11 | 토픽 이름 `{서비스}.{kebab-case}` | event 1 | 편집·커밋 | 차단 | |
| H12 | 이벤트 계약 파일에서 금액 필드가 string이 아님 | event 3 | 편집·커밋 | 차단 | ✓ 계약 테스트 |
| H13 | 이벤트 계약 파일의 필드 이름 변경·삭제·타입 변경 | event 5 | 커밋 | 차단 | |

- **편집·커밋**: 파일 하나만 보면 판단할 수 있는 검사.
- **커밋만**: git 이력(diff)이나 다른 파일(테스트)을 같이 봐야 하는 검사.
- Phase 2 기본 hook(시크릿 검출, 포맷)은 `00-overview.md` §6.1 L3에 따로 있다.

### 3.1 기본 검사 (Phase 2)

| ID | 검사 | 시점 | 결과 |
|---|---|---|---|
| S01 | 형식이 정해진 토큰·개인키 (AWS, GitHub, Notion, Slack, Anthropic, `PRIVATE KEY` 헤더) | 편집·커밋 | 차단 |
| S02 | 키 이름(`password`, `secret`, `token`, `api_key` 등) 옆에 값을 직접 쓴 대입문 | 편집·커밋 | 경고 |
| F01 | UTF-8이 아닌 인코딩 (BOM 있는 UTF-16, 깨진 UTF-8) | 편집·커밋 | 차단 |
| F02 | UTF-8 BOM (`*.ps1` 제외) | 편집·커밋 | 차단 |
| F03 | 줄 끝 공백 (`*.md` 제외) | 편집·커밋 | 경고 |
| F04 | 파일 끝 개행 없음 (빈 파일 제외) | 편집·커밋 | 경고 |
| F05 | 탭 들여쓰기 (`Makefile` 제외) | 편집·커밋 | 경고 |
| C01~C04 | 커밋 메시지 형식·제목 길이·마침표·빈 줄 (`03-conventions/git.md` §4) | 커밋 (commit-msg) | 차단 |
| A01 | 읽기 전용 agent가 허용 목록 밖의 Bash 명령 실행 (§5.1) | Bash 실행 직전 (PreToolUse) | 차단 |

- 시크릿 = 그 값만 알면 남이 시스템에 들어올 수 있는 값(비밀번호, 토큰, 서명 키). git 이력에 남으므로 커밋 **전에** 막는다. 이미 커밋된 값은 폐기 후 재발급한다.
- S02는 오탐(테스트용 값 등)이 있어 경고로 둔다. 코드는 따옴표 문자열만, 설정 파일(yml·properties·.env)은 따옴표 없는 값도 본다. `${ENV_NAME}`, `<...>`, `null` 같은 자리표시자는 통과한다.
- 출력에는 시크릿 원문을 쓰지 않는다(앞 1~4글자만 표시). 검사 결과도 로그·AI 컨텍스트로 퍼지기 때문이다.
- 포맷(F01~F05)은 **텍스트 위생**만 본다. Java 코드 스타일은 build(Spotless, §4.2)가 강제한다. 우회할 수 없는 build가 최종 방어선이기 때문이다(§1).
  - F01·F02는 파일이 사실상 깨지는 경우라 차단한다. UTF-16 파일은 git이 바이너리로 처리해 diff와 다른 검사가 모두 동작하지 않는다(2026-12-11 README 사례). BOM은 셸 스크립트 첫 줄(`#!`)을 깨뜨린다.
  - F03~F05는 동작에 영향이 없어 경고로 둔다. 같은 위반이 여러 줄이면 첫 줄과 줄 수만 한 번 알린다.
  - 예외 이유: `*.ps1`은 Windows PowerShell 5.1이 BOM 없는 UTF-8을 ANSI로 읽는다. `*.md`는 줄 끝 공백 2칸이 줄바꿈 문법이다. `Makefile`은 탭이 문법이다.
  - 줄바꿈(CRLF)은 검사하지 않는다. `.gitattributes`가 커밋 시 LF로 바꾼다(`03-conventions/git.md` §5).

### 3.2 검사 스크립트 구조

```
tools/checks/
├── check.py          # 진입점: 파일 지정 / --staged / --claude-hook / --commit-msg / --agent-guard
├── core.py           # Finding, 차단·경고, 규칙 실행 (1MB 초과 파일 제외, 바이너리는 바이트 규칙만)
├── rules/            # 규칙 하나 = 모듈 하나, __init__.py의 RULES(텍스트)·BYTE_RULES(바이트)에 등록
│   ├── secrets.py    # S01, S02
│   ├── text_format.py # F01, F02 (바이트), F03~F05 (텍스트)
│   ├── commit_msg.py # C01~C04 (파일이 아니라 메시지를 검사하므로 RULES에 넣지 않음)
│   └── agent_guard.py # A01 (파일이 아니라 Bash 명령을 검사하므로 RULES에 넣지 않음)
└── tests/            # 규칙마다 테스트 (python -m unittest discover -s tools/checks -t tools/checks)
```

| 모드 | 호출자 | 검사 대상 | 차단 시 | 경고 시 |
|---|---|---|---|---|
| `check.py FILE...` | 사람, CI | 지정한 파일 | exit 1 | stderr 출력, exit 0 |
| `--staged` | Git pre-commit | index(staged) 내용 | exit 1 | stderr 출력, exit 0 |
| `--claude-hook` | Claude Code PostToolUse | stdin JSON의 `tool_input.file_path` | exit 2 (stderr → Claude) | `additionalContext`로 Claude에게 전달, exit 0 |
| `--commit-msg FILE` | Git commit-msg | 커밋 메시지 파일 | exit 1 | - |
| `--agent-guard` | Claude Code PreToolUse (Bash) | stdin JSON의 `agent_type`, `tool_input.command` | exit 2 (명령 실행 안 함, stderr → Claude) | - |

- `--staged`는 작업 트리가 아니라 index 내용을 읽는다. 커밋되는 것은 index이기 때문이다.

## 4. 나머지 수단 목록 (요약)

| 수단 | 항목 | 만드는 Phase |
|---|---|---|
| build | ArchUnit 규칙(레이어 방향, 기능 간 호출, `@Transactional`, 래퍼 금지, try-catch 금지, `Base*` 위치, `KafkaTemplate` 직접 사용 금지), 계약 테스트, `flyway validate`, `core.hooksPath` 자동 설정 ✅, Maven Enforcer(서비스가 Spring 버전을 직접 쓰지 않음, ADR 0006) ✅, Spotless(Java 코드 스타일) ✅ (✅ 표시는 §4.2) | 3 (frmk) |
| skill | Controller skeleton, 에러 코드 enum, DDL 생성(감사 컬럼·타입), 이벤트 발행(토픽·과거형·날짜 형식) | 5 |
| CLAUDE.md | 롤백은 새 버전 파일, 이벤트 이름 과거형, 호환 깨짐 시 `.v2`, 에러 코드 형식, 클래스·메서드 이름 | 2 (✅ §4.1) |

### 4.1 CLAUDE.md 계층

**결정: 전 영역에 적용되는 규칙은 루트 `CLAUDE.md`, 특정 영역의 규칙은 그 폴더의 `CLAUDE.md`에 둔다.**

- 이유: 루트 `CLAUDE.md`는 모든 세션에 항상 로드된다. 길어질수록 매 작업의 컨텍스트 비용이 늘고 중요한 규칙이 묻힌다. 하위 폴더의 `CLAUDE.md`는 그 폴더의 파일을 다룰 때만 로드된다.
- 규칙은 한 줄로 쓰고 근거 문서 §절을 링크한다. 이유·예외를 옮겨 적지 않는다(문서가 SSOT).
- hook·build가 강제하는 규칙은 하위 `CLAUDE.md`에 다시 쓰지 않는다. 지시로만 강제하는 규칙만 둔다.

| 파일 | 내용 | 만드는 Phase |
|---|---|---|
| `CLAUDE.md` (루트) | 공통 금지 규칙(금액, 시크릿, migration 수정·롤백, 서비스 경계, 커밋 메시지) | 2 |
| `services/CLAUDE.md` | 클래스·메서드 이름, 에러 코드 형식, 이벤트 이름 과거형, 호환 깨짐 시 `.v2` | 2 |
| `frmk/CLAUDE.md` | `Base*` 접두어 등 frmk 규칙 | 3 |
| `batch/CLAUDE.md` | Job 규칙 | 6 |

### 4.2 build 강제: frmk-parent 플러그인

**결정: 빌드 규칙은 `frmk/frmk-parent/pom.xml`에 두어, 이를 상속하는 frmk 모듈·platform·services·batch에 모두 적용한다(ADR 0007 §3).**

| 플러그인 | 실행 시점 | 하는 일 | 위반 시 |
|---|---|---|---|
| Maven Enforcer | validate | Maven 3.9 이상, Java 21 이상, 같은 의존성 중복 선언 금지, 버전 범위·`LATEST`·외부 SNAPSHOT 금지(`com.insuranceerp:*` 제외), Spring Boot(`org.springframework.boot:*`)와 Spring Framework(`org.springframework:*`) 아티팩트 버전이 그룹마다 하나 | 빌드 실패 |
| exec (`git-hooks` profile) | validate | `git config core.hooksPath .githooks` (§2) | - |
| Spotless | verify | Palantir 포맷 검사(`03-conventions/code.md` §6) | 빌드 실패. `mvn spotless:apply`로 수정 |

- **Spring 버전 직접 지정 금지(ADR 0006)**: 서비스가 starter 하나에 `<version>`을 쓰면 그 아티팩트만 다른 버전이 되어 `requireSameVersions`가 실패한다. 규칙 하나 안의 패턴은 모두 같은 버전이어야 하므로 Boot(4.1.x)와 Framework(7.0.x)는 규칙을 나눈다.
- **한계**: 서비스가 BOM 버전 속성(예: `spring-framework.version`)을 바꾸면 그룹 전체가 함께 바뀌어 잡히지 않는다. Spring Cloud는 하위 프로젝트마다 아티팩트 버전이 달라 같은 규칙을 걸 수 없다. 둘 다 POM 리뷰에서 확인한다. `<version>` 직접 지정을 전부 막는 커스텀 Enforcer 규칙은 유지 비용(규칙 모듈·테스트) 때문에 두지 않았다.
- **`core.hooksPath` profile은 `.git`이 있을 때만 켠다**: 소스만 복사한 Docker 빌드처럼 `.git`이 없는 환경에서 git 명령이 실패해 빌드가 깨지지 않게 하기 위해서다.
  - 저장소 루트는 `maven.multiModuleProjectDirectory`로 찾는다. 이 값은 `.mvn/` 폴더가 있는 가장 가까운 상위 폴더다. 그래서 루트에 `.mvn/maven.config`(내용 없음)를 둔다. 하위 모듈만 빌드해도(`cd frmk/frmk-core && mvn validate`) 루트를 가리킨다.
  - 모듈마다 실행되지만 같은 값을 다시 쓸 뿐이라 결과가 같다.
- **플러그인 버전**: Enforcer는 `spring-boot-starter-parent`가 관리하는 버전을 쓴다. exec·Spotless·Palantir 버전은 `frmk-parent`의 properties에서 관리한다.

## 5. 리뷰 agent: convention-reviewer

**결정: 판단이 필요한 규칙은 `convention-reviewer` subagent가 리뷰한다. 지금은 사용자가 필요할 때 호출한다.**

- 정의: `.claude/agents/convention-reviewer.md`
- hook과의 역할 분리(overview 원칙 4): hook은 정규식으로 판정되는 규칙, reviewer는 판단이 필요한 규칙(기능 간 호출, 에러 코드 적합성, 이벤트 이름, 커밋 본문의 "왜", 금액 테스트의 질).
- 금액 테스트: 테스트가 **있는지**는 H03(hook)이 본다. reviewer는 H03 구현 전까지 존재 여부를 대신 확인하고, 구현 후에는 테스트가 경계값·반올림을 실제로 검증하는지만 본다.
- 도구: Read, Grep, Glob, Bash(읽기 명령만, §5.1이 강제). 코드를 수정하지 않는다.
- 대상: 요청에 지정된 대상 → 없으면 staged 변경 → staged가 비어 있으면 마지막 커밋.
- 출력: 위반 / 제안 두 등급, 모든 위반에 근거 문서 §절을 붙인다.

| 실행 시점 | 방식 | Phase |
|---|---|---|
| 필요할 때 호출 | "convention-reviewer로 리뷰해줘" | 2 (지금) |
| PR마다 자동 실행 | CI에서 실행하고 결과를 PR 코멘트로 남김 | 9 |

- 작업마다 자동 실행(Stop hook)은 하지 않는다. 작은 수정에도 실행되어 토큰·시간 비용이 크다.

### 5.1 읽기 전용 agent의 Bash 제한 (A01)

**결정: 읽기 전용 agent의 Bash 명령은 PreToolUse hook이 허용 목록으로 검사한다.**

- 이유: agent 정의의 "읽기 명령만 쓴다"는 지시문이라 지켜진다는 보장이 없다(overview 원칙 4). auto mode에서는 Bash가 확인 없이 실행된다.
- `settings.json`의 permissions(allow/deny)는 쓰지 않는다. 세션 전체에 적용되어 agent별로 나눌 수 없다.
- 원리: subagent가 도구를 호출하면 hook 입력에 `agent_type`(agent 이름)이 들어온다. 메인 세션 호출에는 없다(2026-12-11 실측).
- 허용 목록: `rules/agent_guard.py`의 `READ_ONLY_AGENTS`. 목록에 없는 agent와 메인 세션은 검사하지 않는다.

| agent | 허용 명령 |
|---|---|
| convention-reviewer | `git diff`, `git show`, `git log`, `git status`, `python`/`python3 tools/checks/check.py` |

- `check.py`는 절대경로(`C:/...`, `C:\...`, Git Bash 형식 `/c/...`)로 실행해도 **이 저장소의** `tools/checks/check.py`와 같은 파일이면 허용한다. 이유: subagent는 작업 폴더가 바뀔 수 있어 상대경로가 실패할 수 있고, 실행 환경도 절대경로를 쓰라고 안내한다. 다른 위치의 `check.py`는 차단한다.

- 허용 명령이라도 아래는 차단한다.
  - 명령 연결·치환·리다이렉트(`;` `&` `|` `>` `<` `` ` `` `$` 줄바꿈): 허용 명령 뒤에 다른 명령을 붙이는 우회를 막는다.
  - 파일을 쓰는 옵션(`--output`).
  - git 전역 옵션은 `-C <경로>`, `--no-pager`만 허용한다. subagent는 작업 폴더가 바뀔 수 있어 `-C`를 붙여 실행한다(실측). `-c key=value`는 외부 명령(pager, diff 도구)을 설정할 수 있어 차단한다.
- 새 읽기 전용 agent는 `READ_ONLY_AGENTS`에 이름과 허용 명령을 추가하고, agent 정의의 Bash 안내와 맞춘다.
- 한계: Python이 없으면 `run.sh`가 검사를 건너뛴다(§2). 모든 Bash 호출마다 Python이 한 번 실행된다(수십 ms).

## 6. 검사 스크립트 언어

**결정: Python 3으로 작성한다. 표준 라이브러리만 사용한다.**

- 이유: hook 검사는 대부분 정규식 매칭과 git diff 파싱이다. 이 두 작업은 Python으로 짧고 읽기 쉽게 쓸 수 있다.
- 실행 환경: Windows 개발 PC와 Rocky Linux CI에서 같은 스크립트를 실행한다.

| 단점 | 대응 |
|---|---|
| Windows PC마다 Python을 설치해야 한다 | 개발 환경 설정 문서(`guides/dev-setup.md`)에 설치 단계를 넣는다. Python이 없으면 hook이 실행되지 않으므로 build가 잡는다(§1 원칙) |
| 팀이 다룰 언어가 하나 늘어난다 | 규칙 하나를 함수 하나로 만들고, 규칙마다 테스트를 둔다. 새 규칙은 기존 함수를 복사해서 만든다 |
| PC마다 Python 버전이 다를 수 있다 | 최소 버전을 **3.9**로 정한다(Rocky Linux 9 기본 버전이라 CI에 따로 설치하지 않는다). 3.10 이상 문법(`match`, `X \| Y` 타입 표기)은 쓰지 않는다. 외부 패키지(pip)도 쓰지 않는다 |

## 7. ADR 작성 skill: adr-write

**결정: ADR은 `adr-write` skill로 작성하고, 연결 문서 갱신까지 skill 절차에 넣는다.**

- 정의: `.claude/skills/adr-write/SKILL.md`
- 이유: ADR 0001~0005를 수작업으로 쓰면서 본문보다 **연결 문서 갱신**(overview 결정 표·기술 스택·미결 사항·변경 이력)을 자주 빠뜨렸다. 갱신할 곳이 정해져 있어 체크리스트로 만들 수 있다. 수작업으로 반복한 뒤 skill로 만든다(overview 원칙 3).
- 선택지를 제시한 뒤 사용자가 고르기 전에는 파일을 쓰지 않는다. 이유: 결정은 사용자가 한다(루트 `CLAUDE.md` 작업 방식). 초안을 먼저 쓰면 그 안이 기본값이 되어 대안 검토가 약해진다.
- ADR 대상 기준: 되돌리기 비싼 구조·기술 선택만 ADR로 쓴다. 컨벤션은 `03-conventions/`, 검사·agent·skill 설계는 이 폴더(`02-agent-framework/`)에 결정 절로 남긴다. 이유: ADR이 많아지면 정말 비싼 결정이 묻힌다.
- 기존 ADR을 뒤집을 때는 파일을 고치지 않고 새 ADR을 쓴다. 이유: 결정이 바뀐 과정이 이력으로 남아야 한다.
