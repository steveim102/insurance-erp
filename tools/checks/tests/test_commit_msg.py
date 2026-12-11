"""커밋 메시지 규칙 테스트."""
import unittest

from rules.commit_msg import check


def ids(findings):
    return [f.rule_id for f in findings]


class CommitMsgTest(unittest.TestCase):
    def test_valid_messages_pass(self):
        for msg in (
            "feat(organization): 직급 조회 API 추가",
            "docs: 이벤트 컨벤션 초안 작성",
            "feat(organization)!: 직급 API 응답 필드 이름 변경",
            "fix(platform-gateway): 라우팅 오류 수정\n\n원인과 대응을 적는다.\n",
            "chore: 시크릿 검사 hook 추가\n\n# Please enter the commit message\n# Lines starting with '#' will be ignored",
        ):
            with self.subTest(msg=msg):
                self.assertEqual(check(msg), [])

    def test_auto_messages_pass(self):
        for msg in ("Merge branch 'main' into dev", 'Revert "feat: 추가"', "fixup! feat: 추가"):
            with self.subTest(msg=msg):
                self.assertEqual(check(msg), [])

    def test_bad_header_fails(self):
        for msg in (
            "직급 조회 API 추가",
            "feature(organization): 직급 조회 API 추가",
            "feat(Organization): 대문자 scope",
            "feat:공백 없음",
            "feat(organization):",
            "",
            "# 주석만 있음",
        ):
            with self.subTest(msg=msg):
                self.assertEqual(ids(check(msg)), ["C01"])

    def test_subject_too_long(self):
        self.assertEqual(ids(check("feat: " + "가" * 51)), ["C02"])
        self.assertEqual(check("feat: " + "가" * 50), [])

    def test_subject_period(self):
        self.assertEqual(ids(check("feat: 직급 조회 API 추가.")), ["C03"])

    def test_body_needs_blank_line(self):
        self.assertEqual(ids(check("feat: 직급 조회 API 추가\n본문이 바로 붙음")), ["C04"])


if __name__ == "__main__":
    unittest.main()
