"""텍스트 파일 포맷 검사 (docs/02-agent-framework/enforcement.md §3.1).

- F01 (차단): UTF-8이 아닌 인코딩 (UTF-16, 깨진 UTF-8)
- F02 (차단): UTF-8 BOM
- F03 (경고): 줄 끝 공백
- F04 (경고): 파일 끝 개행 없음
- F05 (경고): 탭 들여쓰기

F01·F02는 바이트를 봐야 하므로 check_bytes, 나머지는 check에서 검사한다.
줄바꿈(CRLF)은 .gitattributes가 커밋 시 LF로 바꾸므로 검사하지 않는다.
"""
import re
from typing import List

from core import ERROR, WARN, Finding, is_text

UTF16_BOMS = (b"\xff\xfe", b"\xfe\xff")
UTF8_BOM = b"\xef\xbb\xbf"

# Windows PowerShell 5.1은 BOM 없는 UTF-8을 ANSI로 읽으므로 BOM을 허용한다
BOM_ALLOWED_SUFFIXES = (".ps1",)
# 줄 끝 공백 2칸이 줄바꿈 문법이다
TRAILING_ALLOWED_SUFFIXES = (".md",)
# 탭이 문법이다
TAB_ALLOWED_NAMES = ("Makefile",)

TAB_INDENT = re.compile(r"^ *\t")


def _name(path: str) -> str:
    return path.replace("\\", "/").rsplit("/", 1)[-1]


def check_bytes(path: str, data: bytes) -> List[Finding]:
    if data.startswith(UTF16_BOMS):
        return [Finding(
            "F01", ERROR, path, 1,
            "UTF-16으로 저장되어 있습니다. git이 바이너리로 처리해 diff와 검사가 동작하지 않습니다. "
            "UTF-8로 다시 저장하세요 (PowerShell 5.1의 `>`·`Out-File` 기본값이 UTF-16입니다).",
        )]
    if not is_text(data):
        return []
    try:
        data.decode("utf-8")
    except UnicodeDecodeError as e:
        return [Finding(
            "F01", ERROR, path, data.count(b"\n", 0, e.start) + 1,
            "UTF-8이 아닌 바이트가 있습니다 (EUC-KR 등). UTF-8로 다시 저장하세요.",
        )]
    if data.startswith(UTF8_BOM) and not _name(path).lower().endswith(BOM_ALLOWED_SUFFIXES):
        return [Finding(
            "F02", ERROR, path, 1,
            "UTF-8 BOM이 있습니다. 셸 스크립트 첫 줄(#!)과 일부 파서가 깨집니다. BOM 없는 UTF-8로 저장하세요.",
        )]
    return []


def _matching_lines(lines: List[str], pattern) -> List[int]:
    return [no for no, line in enumerate(lines, start=1) if pattern(line)]


def check(path: str, text: str) -> List[Finding]:
    if not text:
        return []
    name = _name(path)
    lines = text.splitlines()
    findings: List[Finding] = []

    if not name.lower().endswith(TRAILING_ALLOWED_SUFFIXES):
        hits = _matching_lines(lines, lambda l: l != l.rstrip(" \t"))
        if hits:
            findings.append(Finding("F03", WARN, path, hits[0], f"줄 끝 공백이 {len(hits)}줄 있습니다."))

    if not text.endswith(("\n", "\r")):
        findings.append(Finding("F04", WARN, path, len(lines), "파일 끝에 개행이 없습니다."))

    if name not in TAB_ALLOWED_NAMES:
        hits = _matching_lines(lines, TAB_INDENT.match)
        if hits:
            findings.append(Finding("F05", WARN, path, hits[0], f"탭으로 들여쓴 줄이 {len(hits)}줄 있습니다. 공백으로 바꾸세요."))
    return findings
