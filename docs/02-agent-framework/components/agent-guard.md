# 읽기 전용 agent Bash 제한 (A01)

- 종류: hook (Claude Code PreToolUse, matcher: Bash)
- 정의: `tools/checks/rules/agent_guard.py`, `.claude/settings.json`
- 설계: `enforcement.md` §5.1

## 목적

읽기 전용 subagent(현재 `convention-reviewer`)가 허용 목록 밖의 Bash 명령으로 파일을 바꾸거나 커밋·push하지 못하게 막는다. agent 정의의 지시문을 hook으로 강제한다.

## 입력

stdin JSON의 `agent_type`(subagent 이름, 메인 세션은 없음)과 `tool_input.command`.

## 출력

- 통과: exit 0, 명령 실행.
- 차단: exit 2, 명령을 실행하지 않고 이유를 agent에게 전달한다.
  `Bash:1: [A01] 차단 - convention-reviewer는 읽기 전용 agent입니다. 허용 명령만 실행할 수 있습니다: ...`
- `READ_ONLY_AGENTS`에 없는 agent와 메인 세션은 검사하지 않는다.

## 사용 예시

새 읽기 전용 agent를 추가할 때 `READ_ONLY_AGENTS`에 이름과 허용 명령(앞 토큰)을 넣는다.

```python
READ_ONLY_AGENTS = {
    "convention-reviewer": (("git", "diff"), ("git", "show"), ...),
    "architecture-reviewer": (("git", "diff"), ...),  # 예: Phase 4
}
```

## 검증 기록

| 일자 | 상황 | 결과 |
|---|---|---|
| 2026-12-11 | 임시 hook으로 입력 기록 | subagent 호출에만 `agent_type: "convention-reviewer"`가 들어옴, 메인 세션에는 없음 |
| 2026-12-11 | reviewer가 `git diff --stat && git log -1` 실행 | 차단(`&`) ✓ |
| 2026-12-11 | reviewer가 `git status --short`, `git -C <경로> log -1` 실행 | 통과 ✓ |
| 2026-12-11 | reviewer가 `git -C . commit --dry-run` 실행 | 차단 ✓ |
| 2026-12-11 | 같은 세션의 메인 Bash 호출 | 검사 대상 아님, 차단 없음 ✓ |
| 2026-12-14 | 단위 테스트: 저장소 `check.py` 절대경로(`/`·`\`·`..` 포함·Git Bash 형식), 다른 위치의 `check.py` | 저장소 파일만 통과, 다른 위치는 차단 ✓ |

## 실패 사례와 개선 이력

| 일자 | 무엇이 잘못됐나 | 원인 | 개선 | 커밋 |
|---|---|---|---|---|
| 2026-12-11 | **오탐**: reviewer의 `git -C /c/mywork/insurance-erp status --short`가 차단됨 | subagent는 작업 폴더가 바뀔 수 있다는 안내를 받고 `-C <경로>`를 붙여 실행함. 첫 토큰 비교만 해서 `git -C`를 다른 명령으로 판단 | git 전역 옵션 `-C <경로>`, `--no-pager`는 건너뛰고 판정. `-c key=value`는 외부 명령 설정이 가능해 계속 차단 | `f0acf8a` |
| 2026-12-14 | **오탐**: reviewer의 `python C:/.../tools/checks/check.py <파일>`이 차단됨 | 둘째 토큰을 문자열 `tools/checks/check.py`와만 비교. 실행 환경은 절대경로를 쓰라고 안내함 | 경로를 정규화(`\`→`/`, `/c/`→`C:/`, `realpath`)해 이 저장소의 `check.py`와 같은 파일이면 허용 | `00fdc15` |
| 2026-12-11 | 한계: Python이 없으면 검사를 건너뜀 | `run.sh` 공통 정책 | build가 최종 방어선이나, 이 규칙은 build로 대체할 수 없음. 개발 환경 설정에 Python 필수로 둔다 | - |
