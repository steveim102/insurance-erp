"""컨벤션 검사 진입점. Claude Code hook과 Git pre-commit이 같은 스크립트를 호출한다.

사용법:
  python tools/checks/check.py FILE...        지정한 파일 검사 (차단 시 exit 1)
  python tools/checks/check.py --staged       staged 파일 검사 (Git pre-commit, 차단 시 exit 1)
  python tools/checks/check.py --claude-hook  stdin JSON의 파일 검사 (Claude Code PostToolUse, 차단 시 exit 2)
  python tools/checks/check.py --commit-msg MSG_FILE  커밋 메시지 검사 (Git commit-msg, 차단 시 exit 1)
  python tools/checks/check.py --agent-guard  stdin JSON의 Bash 명령 검사 (Claude Code PreToolUse, 차단 시 exit 2)

설계: docs/02-agent-framework/enforcement.md
"""
import argparse
import json
import os
import subprocess
import sys
from typing import List, Tuple

from core import ERROR, WARN, Finding, run_rules
from rules import BYTE_RULES, RULES, agent_guard, commit_msg

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SKIP_DIRS = (".git/",)


def _relpath(path: str) -> str:
    try:
        rel = os.path.relpath(os.path.abspath(path), REPO_ROOT)
    except ValueError:  # Windows에서 드라이브가 다른 경우
        rel = path
    return rel.replace("\\", "/")


def _skipped(rel: str) -> bool:
    return rel.startswith("../") or any(rel.startswith(d) for d in SKIP_DIRS)


def check_files(paths: List[str]) -> List[Finding]:
    findings: List[Finding] = []
    for path in paths:
        rel = _relpath(path)
        if _skipped(rel) or not os.path.isfile(path):
            continue
        with open(path, "rb") as f:
            findings.extend(run_rules(RULES, rel, f.read(), BYTE_RULES))
    return findings


def _git(*args: str) -> bytes:
    return subprocess.run(["git", *args], cwd=REPO_ROOT, check=True, capture_output=True).stdout


def check_staged() -> List[Finding]:
    # 작업 트리가 아니라 index(staged) 내용을 검사한다. 커밋되는 것은 index이기 때문이다.
    names = _git("diff", "--cached", "--name-only", "--diff-filter=ACMR", "-z").decode("utf-8")
    findings: List[Finding] = []
    for rel in filter(None, names.split("\0")):
        if _skipped(rel):
            continue
        findings.extend(run_rules(RULES, rel, _git("show", f":{rel}"), BYTE_RULES))
    return findings


def split(findings: List[Finding]) -> Tuple[List[Finding], List[Finding]]:
    errors = [f for f in findings if f.severity == ERROR]
    warns = [f for f in findings if f.severity == WARN]
    return errors, warns


def run_cli(findings: List[Finding]) -> int:
    errors, warns = split(findings)
    for f in errors + warns:
        print(f.format(), file=sys.stderr)
    if errors:
        print(f"\n검사 실패: 차단 {len(errors)}건, 경고 {len(warns)}건", file=sys.stderr)
        return 1
    return 0


def run_claude_hook() -> int:
    payload = json.loads(sys.stdin.buffer.read().decode("utf-8"))
    path = payload.get("tool_input", {}).get("file_path")
    if not path:
        return 0
    errors, warns = split(check_files([path]))
    if errors:
        # exit 2: stderr가 Claude에게 전달되어 다시 고치게 한다
        print("\n".join(f.format() for f in errors + warns), file=sys.stderr)
        return 2
    if warns:
        print(json.dumps({
            "hookSpecificOutput": {
                "hookEventName": "PostToolUse",
                "additionalContext": "\n".join(f.format() for f in warns),
            }
        }, ensure_ascii=False))
    return 0


def run_agent_guard() -> int:
    payload = json.loads(sys.stdin.buffer.read().decode("utf-8"))
    command = payload.get("tool_input", {}).get("command", "")
    errors = agent_guard.check(payload.get("agent_type"), command)
    if errors:
        # exit 2: 명령을 실행하지 않고 stderr를 Claude에게 전달한다
        print("\n".join(f.format() for f in errors), file=sys.stderr)
        return 2
    return 0


def main() -> int:
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="insurance-erp 컨벤션 검사")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--staged", action="store_true", help="staged 파일 검사 (Git pre-commit)")
    mode.add_argument("--claude-hook", action="store_true", help="Claude Code PostToolUse hook 입력 처리")
    mode.add_argument("--commit-msg", metavar="MSG_FILE", help="커밋 메시지 파일 검사 (Git commit-msg)")
    mode.add_argument("--agent-guard", action="store_true", help="읽기 전용 agent의 Bash 명령 검사 (Claude Code PreToolUse)")
    parser.add_argument("files", nargs="*")
    args = parser.parse_args()

    if args.commit_msg:
        with open(args.commit_msg, encoding="utf-8", errors="replace") as f:
            return run_cli(commit_msg.check(f.read()))
    if args.claude_hook:
        return run_claude_hook()
    if args.agent_guard:
        return run_agent_guard()
    if args.staged:
        return run_cli(check_staged())
    return run_cli(check_files(args.files))


if __name__ == "__main__":
    sys.exit(main())
