"""시크릿 검출 규칙 테스트.

가짜 토큰은 문자열을 이어 붙여 만든다. 이 파일 자체가 S01에 걸리지 않게 하기 위해서다.
"""
import unittest

from core import ERROR, WARN
from rules.secrets import check

GITHUB = "gh" + "p_" + "a1B2" * 9
NOTION = "nt" + "n_" + "Ab3d" * 11
AWS = "AK" + "IA" + "ABCDEFGHIJKLMNOP"
SLACK = "xo" + "xb-" + "1234567890-abcdef"
ANTHROPIC = "sk-" + "ant-" + "api03-" + "x" * 30
PRIVATE_KEY = "-----BEGIN " + "RSA PRIVATE KEY-----"


def ids(findings):
    return [(f.rule_id, f.severity) for f in findings]


class TokenTest(unittest.TestCase):
    def test_known_token_formats_are_blocked(self):
        for token in (GITHUB, NOTION, AWS, SLACK, ANTHROPIC, PRIVATE_KEY):
            with self.subTest(token=token[:6]):
                self.assertEqual(ids(check("a.txt", f"value: {token}")), [("S01", ERROR)])

    def test_token_is_masked_in_message(self):
        message = check("a.txt", GITHUB)[0].message
        self.assertNotIn(GITHUB, message)
        self.assertIn("ghp_***", message)

    def test_line_number(self):
        self.assertEqual(check("a.txt", "a\nb\n" + NOTION)[0].line, 3)

    def test_token_and_assignment_on_same_line_reports_once(self):
        self.assertEqual(ids(check("a.java", f'String token = "{GITHUB}";')), [("S01", ERROR)])


class AssignmentTest(unittest.TestCase):
    def test_quoted_literal_in_code_warns(self):
        self.assertEqual(ids(check("A.java", 'String dbPassword = "s3cr3t!";')), [("S02", WARN)])

    def test_bare_value_in_config_warns(self):
        for path, line in (
            ("application.yml", "    password: s3cr3t!"),
            ("app.properties", "spring.datasource.password=s3cr3t!"),
            (".env", "DB_PASSWORD=s3cr3t!"),
        ):
            with self.subTest(path=path):
                self.assertEqual(ids(check(path, line)), [("S02", WARN)])

    def test_placeholders_pass(self):
        for line in (
            "password: ${DB_PASSWORD}",
            "password: ${DB_PASSWORD:}",
            'password = "<your-password>"',
            "DB_PASSWORD=",
            "token: null",
            "password: ****",
        ):
            with self.subTest(line=line):
                self.assertEqual(check("application.yml", line), [])

    def test_code_without_literal_passes(self):
        self.assertEqual(check("A.java", "String password = request.getPassword();"), [])

    def test_bare_value_outside_config_passes(self):
        self.assertEqual(check("README.md", "password: s3cr3t!"), [])

    def test_short_value_is_masked(self):
        message = check("A.java", 'password = "abcd";')[0].message
        self.assertNotIn("abcd", message)


if __name__ == "__main__":
    unittest.main()
