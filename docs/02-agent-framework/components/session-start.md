# core.hooksPath 자동 설정

- 종류: hook (Claude Code SessionStart)
- 정의: `.claude/settings.json`
- 설계: `enforcement.md` §2

## 목적

clone 후 `git config core.hooksPath .githooks`를 잊어 Git hook(pre-commit, commit-msg)이 동작하지 않는 일을 막는다. `core.hooksPath`는 로컬 설정이라 clone할 때 따라오지 않는다.

## 입력

없음. Claude Code 세션이 시작될 때 실행된다.

## 출력

`git -C "$CLAUDE_PROJECT_DIR" config core.hooksPath .githooks`를 실행한다. 이미 설정되어 있으면 값이 바뀌지 않는다.

## 사용 예시

```
$ git config core.hooksPath
.githooks
```

Claude Code를 쓰지 않는 개발자는 Maven 빌드(`mvn validate` 이상)가 같은 설정을 한다(`enforcement.md` §4.2). 빌드 전에 커밋하려면 위 설정을 직접 한 번 실행한다.

## 검증 기록

| 일자 | 상황 | 결과 |
|---|---|---|
| 2026-12-11 | 세션 시작 후 `git config core.hooksPath` 확인 | `.githooks` ✓. 이후 모든 커밋에서 pre-commit·commit-msg가 실행됨 |
| 2026-12-16 | 설정을 지운 뒤 루트에서 `mvn clean verify`, 다시 지운 뒤 `frmk/frmk-core`에서 `mvn validate` | 두 경우 모두 `.githooks` ✓ |
| 2026-12-16 | `.git` 없이 소스만 복사한 폴더에서 `mvn validate` | profile이 꺼져 git을 실행하지 않고 빌드 성공 ✓ |

## 실패 사례와 개선 이력

| 일자 | 무엇이 잘못됐나 | 원인 | 개선 | 커밋 |
|---|---|---|---|---|
| 2026-12-11 | 한계: Claude Code를 쓰지 않으면 설정되지 않음 | SessionStart는 Claude Code 세션에서만 실행 | Maven 빌드에서 자동 설정(`enforcement.md` §4.2) | Phase 3-2 build 커밋 |
