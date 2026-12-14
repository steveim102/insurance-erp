"""읽기 전용 agent의 Bash 명령 검사 (docs/02-agent-framework/enforcement.md §5).

파일 규칙과 달리 agent 종류와 명령 하나를 받는다. Claude Code PreToolUse hook에서만 실행한다.

- A01: 읽기 전용 agent가 허용 목록 밖의 Bash 명령을 실행
"""
import os
import re
import shlex
from typing import List, Optional, Tuple

from core import ERROR, Finding

# agent 이름 → 허용 명령(앞 토큰). 목록에 없는 agent와 메인 세션은 검사하지 않는다.
READ_ONLY_AGENTS = {
    "convention-reviewer": (
        ("git", "diff"),
        ("git", "show"),
        ("git", "log"),
        ("git", "status"),
        ("python", "tools/checks/check.py"),
        ("python3", "tools/checks/check.py"),
    ),
}

# 명령 연결·치환·리다이렉트. 허용 명령 뒤에 다른 명령을 붙이는 우회를 막는다.
SHELL_META = (";", "&", "|", ">", "<", "`", "$", "\n", "\r")
# 허용 명령이라도 파일을 쓰는 옵션
WRITE_OPTIONS = ("--output",)
PATH = "Bash"

# 이 저장소의 check.py. 절대경로로 실행해도 이 파일이면 상대경로와 같게 판정한다.
CHECK_SCRIPT = "tools/checks/check.py"
REPO_CHECK_SCRIPT = os.path.realpath(os.path.join(os.path.dirname(__file__), "..", "check.py"))
# Git Bash 경로(/c/...). Windows Python은 이 형식을 모른다.
MSYS_DRIVE = re.compile(r"^/([a-zA-Z])/")


def _block(message: str) -> List[Finding]:
    return [Finding("A01", ERROR, PATH, 1, message)]


def _script(token: str) -> str:
    """이 저장소의 check.py를 가리키는 절대경로를 상대경로로 바꾼다. 다른 경로는 그대로 둔다."""
    path = token.replace("\\", "/")
    if os.name == "nt":
        path = MSYS_DRIVE.sub(r"\1:/", path)
    if not os.path.isabs(path):
        return token
    same = os.path.normcase(os.path.realpath(path)) == os.path.normcase(REPO_CHECK_SCRIPT)
    return CHECK_SCRIPT if same else token


def _tokens(command: str) -> Optional[List[str]]:
    try:
        tokens = shlex.split(command)
    except ValueError:  # 따옴표가 닫히지 않은 경우
        return None
    # git 전역 옵션 중 -C <경로>, --no-pager만 건너뛴다. -c key=value는 외부 명령을 설정할 수 있어 허용하지 않는다.
    while len(tokens) > 1 and tokens[0] == "git" and tokens[1] in ("-C", "--no-pager"):
        del tokens[1:3 if tokens[1] == "-C" else 2]
    tokens = [t.removeprefix("./") if i == 1 else t for i, t in enumerate(tokens)]
    if len(tokens) > 1 and tokens[0] in ("python", "python3"):
        tokens[1] = _script(tokens[1])
    return tokens


def _allowed(tokens: List[str], allow: Tuple[Tuple[str, ...], ...]) -> bool:
    return any(tuple(tokens[:len(prefix)]) == prefix for prefix in allow)


def check(agent_type: Optional[str], command: str) -> List[Finding]:
    allow = READ_ONLY_AGENTS.get(agent_type or "")
    if allow is None:
        return []

    names = ", ".join(" ".join(p) for p in allow)
    meta = [m for m in SHELL_META if m in command]
    if meta:
        return _block(
            f"{agent_type}는 읽기 전용 agent입니다. 명령 연결·리다이렉트({' '.join(repr(m) for m in meta)})를 "
            f"쓸 수 없습니다. 허용 명령을 하나씩 실행하세요: {names}"
        )

    tokens = _tokens(command)
    if not tokens or not _allowed(tokens, allow):
        return _block(f"{agent_type}는 읽기 전용 agent입니다. 허용 명령만 실행할 수 있습니다: {names}")

    if any(t.startswith(WRITE_OPTIONS) for t in tokens):
        return _block(f"{agent_type}는 파일을 쓰는 옵션({', '.join(WRITE_OPTIONS)})을 쓸 수 없습니다.")
    return []
