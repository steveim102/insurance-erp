"""텍스트 파일 포맷 규칙 테스트."""
import unittest

from core import ERROR, WARN, run_rules
from rules import BYTE_RULES, RULES
from rules.text_format import check, check_bytes


def ids(findings):
    return [(f.rule_id, f.severity) for f in findings]


class EncodingTest(unittest.TestCase):
    def test_utf8_passes(self):
        self.assertEqual(check_bytes("a.md", "# 보험 ERP\n".encode("utf-8")), [])

    def test_utf16_blocked(self):
        for encoding in ("utf-16-le", "utf-16-be"):
            with self.subTest(encoding=encoding):
                bom = b"\xff\xfe" if encoding.endswith("le") else b"\xfe\xff"
                data = bom + "# insurance-erp\r\n".encode(encoding)
                self.assertEqual(ids(check_bytes("README.md", data)), [("F01", ERROR)])

    def test_utf16_blocked_through_run_rules(self):
        # UTF-16은 NUL 바이트 때문에 바이너리로 분류된다. 그래도 F01은 잡아야 한다.
        data = b"\xff\xfe" + "# insurance-erp\r\n".encode("utf-16-le")
        self.assertEqual(ids(run_rules(RULES, "README.md", data, BYTE_RULES)), [("F01", ERROR)])

    def test_invalid_utf8_blocked_with_line(self):
        data = "첫 줄\n".encode("utf-8") + "둘째 줄".encode("euc-kr")
        findings = check_bytes("a.sql", data)
        self.assertEqual(ids(findings), [("F01", ERROR)])
        self.assertEqual(findings[0].line, 2)

    def test_binary_passes(self):
        self.assertEqual(check_bytes("a.png", b"\x89PNG\r\n\x1a\n\x00\x00\xff"), [])

    def test_bom_blocked(self):
        self.assertEqual(ids(check_bytes("run.sh", b"\xef\xbb\xbf#!/bin/sh\n")), [("F02", ERROR)])

    def test_bom_allowed_for_powershell(self):
        self.assertEqual(check_bytes("setup.ps1", b"\xef\xbb\xbfWrite-Host 1\r\n"), [])

    def test_bom_file_still_runs_text_rules(self):
        data = b"\xef\xbb\xbfa = 1  \n"
        self.assertEqual(ids(run_rules(RULES, "a.py", data, BYTE_RULES)), [("F02", ERROR), ("F03", WARN)])


class TextTest(unittest.TestCase):
    def test_clean_text_passes(self):
        self.assertEqual(check("a.py", "def f():\n    return 1\n"), [])

    def test_empty_file_passes(self):
        self.assertEqual(check(".gitkeep", ""), [])

    def test_trailing_whitespace_reports_first_line_and_count(self):
        findings = check("a.java", "a\nb \nc\t\nd\n")
        self.assertEqual(ids(findings), [("F03", WARN)])
        self.assertEqual(findings[0].line, 2)
        self.assertIn("2줄", findings[0].message)

    def test_trailing_whitespace_allowed_in_markdown(self):
        self.assertEqual(check("docs/a.md", "줄바꿈  \n다음 줄\n"), [])

    def test_crlf_is_not_trailing_whitespace(self):
        self.assertEqual(check("a.bat", "echo 1\r\necho 2\r\n"), [])

    def test_missing_final_newline(self):
        findings = check("a.yml", "a: 1\nb: 2")
        self.assertEqual(ids(findings), [("F04", WARN)])
        self.assertEqual(findings[0].line, 2)

    def test_tab_indent(self):
        findings = check("a.yml", "a:\n\tb: 1\n  \tc: 2\n")
        self.assertEqual(ids(findings), [("F05", WARN)])
        self.assertEqual(findings[0].line, 2)

    def test_tab_inside_line_passes(self):
        self.assertEqual(check("a.tsv", "a\tb\n"), [])

    def test_tab_allowed_in_makefile(self):
        self.assertEqual(check("infra/Makefile", "all:\n\techo 1\n"), [])


if __name__ == "__main__":
    unittest.main()
