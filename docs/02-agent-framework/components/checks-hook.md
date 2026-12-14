# 컨벤션 검사 hook

- 종류: hook (Claude Code PostToolUse + Git pre-commit / commit-msg)
- 정의: `tools/checks/`, `.claude/settings.json`, `.githooks/`
- 설계: `enforcement.md` §2(구조), §3(검사 목록), §3.2(스크립트 구조)

## 목적

정규식으로 판정할 수 있는 컨벤션 위반을 AI가 고칠 때와 사람이 커밋할 때 **같은 스크립트로** 막는다.

## 입력

| 호출 | 입력 |
|---|---|
| Claude Code PostToolUse (Edit·Write·MultiEdit) | stdin JSON의 `tool_input.file_path` |
| Git pre-commit | staged 파일의 index 내용 |
| Git commit-msg | 커밋 메시지 파일 |
| 사람·CI | `python tools/checks/check.py <파일>...` |

## 출력

- 차단: Claude에게는 exit 2와 stderr(다시 고치게 함), git에는 exit 1(커밋 실패).
- 경고: 메시지만 보여 주고 통과한다.
- 형식: `경로:줄: [규칙ID] 차단|경고 - 메시지`

현재 규칙: S01·S02(시크릿), C01~C04(커밋 메시지), F01~F05(포맷). 목록과 결과(차단/경고)는 `enforcement.md` §3.1.

## 사용 예시

```
$ git commit -m "직급 조회 추가"
COMMIT_EDITMSG:1: [C01] 차단 - 첫 줄은 'type(scope): 제목' 형식이어야 합니다. type: feat, fix, ...

$ python tools/checks/check.py probe.md
probe.md:1: [F02] 차단 - UTF-8 BOM이 있습니다. ...
검사 실패: 차단 1건, 경고 0건
```

## 검증 기록

| 일자 | 상황 | 결과 |
|---|---|---|
| 2026-12-11 | Claude가 만든 커밋 4개(`9dcf3b8`, `7df1dda`, `f0acf8a`, `2f66499`) | `core.hooksPath` 설정 상태에서 pre-commit·commit-msg 통과, 오차단 없음 |
| 2026-12-11 | F 규칙 도입 후 저장소 전체 파일 검사 | 차단 0건. F04 기존 위반 1건(`retro/phase0-claude-config.md`) 수정 |
| 2026-12-11 | PowerShell `echo > 파일`로 만든 파일 검사 | F02(BOM)로 차단됨 |

## 실패 사례와 개선 이력

| 일자 | 무엇이 잘못됐나 | 원인 | 개선 | 커밋 |
|---|---|---|---|---|
| 2026-12-11 | **미탐**: UTF-16으로 저장된 `README.md`가 모든 검사를 건너뛰고 커밋됨 | UTF-16은 NUL 바이트가 있어 `core.py`가 바이너리로 분류해 건너뜀 | F01·F02 추가, 바이트 규칙을 바이너리 판정보다 먼저 실행 | `ad99d2b` |
| 2026-12-11 | **미탐**: 본문("왜") 없는 커밋이 통과(`ad99d2b`, `5e52b29`) | git.md §4-5는 지시(CLAUDE.md) 수준이라 hook이 검사하지 않음 | 고치지 않음(한계). 본문 필요 여부는 판단이 필요해 hook으로 강제하지 않는다. `convention-reviewer`가 커밋 후 리뷰로 보완 | - |
| 2026-12-14 | 한계: BOM 없는 UTF-16은 F01이 잡지 못함 | NUL 바이트 때문에 바이너리로 판정되어 텍스트 규칙을 건너뜀. NUL 비율로 탐지하면 이미지 등 바이너리를 오차단할 수 있음 | 고치지 않음(한계). 실제 발생 경로인 PowerShell 5.1 `>`·`Out-File`은 항상 BOM을 붙여 지금 규칙이 잡는다. 발생하면 탐지 추가를 다시 검토 | - |
| 2026-12-11 | 한계: Python이 없는 PC에서는 검사를 건너뜀 | `run.sh`가 경고 후 통과시키도록 설계 | build가 최종 방어선(Phase 3) | - |
