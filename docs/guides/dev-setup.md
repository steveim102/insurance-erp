# 개발 환경 설정

- 상태: 초안 (Phase 2 범위. JDK·Maven·Docker는 Phase 3 이후 추가)
- 일자: 2026-12-14
- 관련: `02-agent-framework/enforcement.md` §2(hook 구조), §6(검사 스크립트 언어), `03-conventions/git.md` §5(줄바꿈)

clone한 뒤 한 번만 하면 된다. 이 설정이 없으면 컨벤션 검사 hook이 돌지 않아 위반 커밋이 그대로 들어간다.

## 1. 필수 도구

| 도구 | 버전 | 확인 명령 | 이유 |
|---|---|---|---|
| Git | 2.x (Windows는 Git for Windows) | `git --version` | Windows의 Git Bash가 hook 스크립트(`sh`)를 실행한다 |
| Python | 3.9 이상, 외부 패키지 불필요 | `python --version` 또는 `python3 --version` | 검사 스크립트(`tools/checks/`)가 Python이다 (`enforcement.md` §6) |

- Windows: python.org 설치 프로그램에서 **Add python.exe to PATH**를 체크한다. Microsoft Store 별칭(`python` 입력 시 Store가 열림)만 있으면 검사가 건너뛰어진다.
- Rocky Linux 9: 기본 `python3`(3.9)를 그대로 쓴다.
- Python이 없으면 hook은 경고만 출력하고 커밋을 통과시킨다(`tools/checks/run.sh`). 검사가 **조용히 꺼진 상태**이므로 반드시 설치한다.

## 2. Git hook 연결

```sh
git clone https://github.com/steveim102/insurance-erp.git
cd insurance-erp
git config core.hooksPath .githooks
```

- `core.hooksPath`는 로컬 설정이라 clone할 때 따라오지 않는다. 그래서 hook 파일을 `.githooks/`에 두고 직접 연결한다(`enforcement.md` §2).
- Claude Code로 이 저장소를 열면 SessionStart hook이 자동으로 설정한다. Claude Code를 쓰지 않으면 위 명령을 직접 실행한다.

| hook | 실행 시점 | 검사 |
|---|---|---|
| `pre-commit` | `git commit` 직전 | staged 파일: 시크릿(S01·S02), 텍스트 포맷(F01~F05) |
| `commit-msg` | 커밋 메시지 입력 후 | 메시지 형식(C01~C04, `git.md` §4) |

## 3. 동작 확인

```sh
git config core.hooksPath
# .githooks

git commit --allow-empty -m "훅 확인"
# COMMIT_EDITMSG:1: [C01] 차단 - 첫 줄은 'type(scope): 제목' 형식이어야 합니다. ...
# 검사 실패: 차단 1건, 경고 0건
```

- 커밋이 **차단되면** 정상이다. 형식이 틀린 메시지라 커밋은 만들어지지 않는다.
- 커밋이 만들어졌다면 hook이 연결되지 않은 것이다. `git reset --soft HEAD~1`로 되돌리고 §2를 다시 확인한다.
- `[checks] Python 3.9 이상을 찾지 못해 검사를 건너뜁니다`가 나오면 §1의 Python 설치와 PATH를 확인한다.

파일을 직접 검사하거나 검사 스크립트를 고친 뒤 테스트를 돌릴 때:

```sh
python tools/checks/check.py <파일>...
python -m unittest discover -s tools/checks -t tools/checks
```

## 4. Windows 주의사항

| 상황 | 문제 | 대응 |
|---|---|---|
| PowerShell 5.1에서 `>`·`Out-File`로 파일 생성 | UTF-16으로 저장되어 git이 바이너리로 처리한다 (F01 차단) | 편집기(IntelliJ, VS Code)로 만든다. 스크립트로 만들어야 하면 `[IO.File]::WriteAllText(경로, 내용)`을 쓴다(BOM 없는 UTF-8) |
| PowerShell 5.1에서 `Out-File`·`Set-Content`에 `-Encoding utf8` 지정 | UTF-8 BOM이 붙는다 (F02 차단, `*.ps1`만 예외) | 위와 같다 |
| 편집기가 CRLF로 저장 | 커밋할 때 `.gitattributes`가 LF로 바꾼다 | 따로 할 일 없음. `core.autocrlf`는 바꾸지 않는다 (`git.md` §5) |

## 5. 우회 금지

- `git commit --no-verify`는 hook을 건너뛴다. 쓰지 않는다. 오탐이면 검사 규칙을 고친다(규칙과 테스트는 `tools/checks/rules/`, 기록은 `02-agent-framework/components/`).
- 우회한 커밋도 Phase 3 이후 build(CI)가 다시 검사한다(`enforcement.md` §1).
