"""등록된 파일 검사 규칙 목록. 새 규칙은 모듈을 만들고 여기에 추가한다.

commit_msg는 파일이 아니라 커밋 메시지를 검사하므로 RULES에 넣지 않는다.
"""
from rules import secrets, text_format

RULES = [
    secrets.check,
    text_format.check,
]

# 디코딩 전 바이트를 검사하는 규칙 (core.run_rules의 byte_rules)
BYTE_RULES = [
    text_format.check_bytes,
]
