"""검사 공통 모델과 실행기.

규칙 하나 = 함수 하나. 각 규칙은 (경로, 내용)을 받아 Finding 목록을 돌려준다.
Python 3.9 호환을 유지한다 (docs/02-agent-framework/enforcement.md §6).
"""
from dataclasses import dataclass
from typing import Callable, Iterable, List

ERROR = "error"  # 차단
WARN = "warn"    # 경고만 출력하고 통과

MAX_BYTES = 1024 * 1024  # 1MB 넘는 파일은 생성물로 보고 검사하지 않는다


@dataclass(frozen=True)
class Finding:
    rule_id: str
    severity: str
    path: str
    line: int
    message: str

    def format(self) -> str:
        label = "차단" if self.severity == ERROR else "경고"
        return f"{self.path}:{self.line}: [{self.rule_id}] {label} - {self.message}"


Rule = Callable[[str, str], List[Finding]]


def is_text(data: bytes) -> bool:
    return b"\x00" not in data[:8192]


def run_rules(rules: Iterable[Rule], path: str, data: bytes) -> List[Finding]:
    if len(data) > MAX_BYTES or not is_text(data):
        return []
    text = data.decode("utf-8", errors="replace")
    findings: List[Finding] = []
    for rule in rules:
        findings.extend(rule(path, text))
    return findings
