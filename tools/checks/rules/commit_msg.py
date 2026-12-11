"""커밋 메시지 검사 (docs/03-conventions/git.md).

파일 규칙과 달리 커밋 메시지 하나를 받는다. commit-msg hook에서만 실행한다.

- C01: 첫 줄 형식 type(scope): 제목
- C02: 제목 50자 이하
- C03: 제목 끝 마침표 금지
- C04: 제목과 본문 사이 빈 줄
"""
import re
from typing import List

from core import ERROR, Finding

TYPES = ("feat", "fix", "refactor", "test", "docs", "build", "chore")
HEADER = re.compile(r"^(?P<type>[a-z]+)(?:\((?P<scope>[a-z0-9]+(?:-[a-z0-9]+)*)\))?!?: (?P<subject>\S.*)$")
AUTO_MESSAGE = re.compile(r"^(?:Merge |Revert \"|fixup! |squash! |amend! )")
MAX_SUBJECT = 50
PATH = "COMMIT_EDITMSG"


def _error(rule_id: str, line: int, message: str) -> Finding:
    return Finding(rule_id, ERROR, PATH, line, message)


def check(text: str) -> List[Finding]:
    lines = [l.rstrip() for l in text.splitlines() if not l.startswith("#")]
    while lines and not lines[0]:
        lines.pop(0)
    if not lines:
        return [_error("C01", 1, "커밋 메시지가 비어 있습니다.")]

    header = lines[0]
    if AUTO_MESSAGE.match(header):
        return []

    m = HEADER.match(header)
    if not m or m.group("type") not in TYPES:
        return [_error(
            "C01", 1,
            f"첫 줄은 'type(scope): 제목' 형식이어야 합니다. type: {', '.join(TYPES)}. "
            "예: feat(organization): 직급 조회 API 추가",
        )]

    findings: List[Finding] = []
    subject = m.group("subject")
    if len(subject) > MAX_SUBJECT:
        findings.append(_error("C02", 1, f"제목이 {len(subject)}자입니다. {MAX_SUBJECT}자 이하로 줄이세요."))
    if subject.endswith("."):
        findings.append(_error("C03", 1, "제목 끝의 마침표를 지우세요."))
    if len(lines) > 1 and lines[1]:
        findings.append(_error("C04", 2, "제목 다음 줄은 비워야 합니다."))
    return findings
