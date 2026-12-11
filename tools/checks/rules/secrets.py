"""시크릿 검출.

- S01 (차단): 형식이 정해진 토큰·개인키
- S02 (경고): 키 이름 옆에 값을 직접 쓴 대입문 (password = "...")

출력에는 시크릿 원문을 쓰지 않는다. 앞 4글자만 보이고 나머지는 가린다.
"""
import re
from typing import List

from core import ERROR, WARN, Finding

TOKEN_PATTERNS = [
    ("AWS 액세스 키", re.compile(r"\b(?:AKIA|ASIA)[0-9A-Z]{16}\b")),
    ("GitHub 토큰", re.compile(r"\bgh[pousr]_[A-Za-z0-9]{36,}\b")),
    ("GitHub 토큰", re.compile(r"\bgithub_pat_[A-Za-z0-9_]{22,}\b")),
    ("Notion 토큰", re.compile(r"\bntn_[A-Za-z0-9]{40,}\b")),
    ("Notion 토큰", re.compile(r"\bsecret_[A-Za-z0-9]{43}\b")),
    ("Slack 토큰", re.compile(r"\bxox[abprs]-[A-Za-z0-9-]{10,}")),
    ("Anthropic API 키", re.compile(r"\bsk-ant-[A-Za-z0-9_-]{20,}")),
    ("개인키", re.compile(r"-----BEGIN (?:RSA |EC |DSA |OPENSSH |ENCRYPTED )?PRIVATE KEY-----")),
]

KEY_NAME = r"[\w.-]*(?:password|passwd|pwd|secret|token|api[_-]?key|access[_-]?key|private[_-]?key)[\w.-]*"

# 코드: 따옴표로 감싼 문자열을 대입한 경우만 본다 (password = getPassword() 같은 오탐 방지)
QUOTED_ASSIGN = re.compile(r"(?i)\b" + KEY_NAME + r"\s*[:=]\s*([\"'])(?P<value>[^\"'\s]+)\1")
# 설정 파일(yml, properties, .env): 따옴표 없는 값도 본다
BARE_ASSIGN = re.compile(r"(?i)^\s*" + KEY_NAME + r"\s*[:=]\s*[\"']?(?P<value>[^\s\"'#]+)")

CONFIG_SUFFIXES = (".yml", ".yaml", ".properties", ".env", ".conf", ".ini", ".toml")

# 실제 값이 아닌 자리표시자
PLACEHOLDER = re.compile(r"^(?:\$\{.*\}|\$[A-Z_]+|<.*>|\{\{.*\}\}|%\(.*\)s?|null|none|true|false|changeme|\*+|x+)$", re.I)


def _mask(value: str) -> str:
    keep = 4 if len(value) >= 16 else 1
    return value[:keep] + "***"


def _is_config(path: str) -> bool:
    name = path.replace("\\", "/").rsplit("/", 1)[-1].lower()
    return name.endswith(CONFIG_SUFFIXES) or name.startswith(".env")


def check(path: str, text: str) -> List[Finding]:
    findings: List[Finding] = []
    config = _is_config(path)
    for no, line in enumerate(text.splitlines(), start=1):
        token_found = False
        for label, pattern in TOKEN_PATTERNS:
            m = pattern.search(line)
            if m:
                token_found = True
                findings.append(Finding(
                    "S01", ERROR, path, no,
                    f"{label} 형식의 값이 있습니다 ({_mask(m.group(0))}). "
                    "환경변수나 Docker secrets로 옮기고, 이미 노출된 값은 폐기 후 재발급하세요.",
                ))
                break
        if token_found:
            continue

        m = QUOTED_ASSIGN.search(line) or (BARE_ASSIGN.search(line) if config else None)
        if m:
            value = m.group("value")
            if len(value) >= 4 and not PLACEHOLDER.match(value):
                findings.append(Finding(
                    "S02", WARN, path, no,
                    f"시크릿으로 보이는 값을 직접 썼습니다 ({_mask(value)}). "
                    "실제 값이면 ${ENV_NAME} 형식으로 바꾸세요.",
                ))
    return findings
