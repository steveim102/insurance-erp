"""읽기 전용 agent의 Bash 명령 검사 테스트."""
import os
import tempfile
import unittest

from rules.agent_guard import REPO_CHECK_SCRIPT, check

AGENT = "convention-reviewer"


def ids(findings):
    return [f.rule_id for f in findings]


class AgentGuardTest(unittest.TestCase):
    def test_other_agents_and_main_session_pass(self):
        for agent in (None, "", "general-purpose", "Explore"):
            with self.subTest(agent=agent):
                self.assertEqual(check(agent, "git commit -m 'x' && git push"), [])

    def test_read_commands_pass(self):
        for cmd in (
            "git diff --cached",
            "git diff --cached --stat -- docs/",
            "git show HEAD",
            "git show :docs/00-overview.md",
            "git log --oneline -5",
            "git status --short",
            "python tools/checks/check.py docs/00-overview.md",
            "python3 tools/checks/check.py --staged",
            "python ./tools/checks/check.py a.md",
            "git -C /c/mywork/insurance-erp status --short",
            "git --no-pager log -1",
            "git -C . --no-pager diff --cached",
        ):
            with self.subTest(cmd=cmd):
                self.assertEqual(check(AGENT, cmd), [])

    def test_other_commands_blocked(self):
        for cmd in (
            "git commit -m 'x'",
            "git push",
            "git add -A",
            "git checkout -- a.md",
            "git -C . commit -m x",
            "git -c core.pager=rm diff",
            "git -C",
            "sed -i 's/a/b/' a.md",
            "rm -rf docs",
            "python -c 'open(\"a\",\"w\")'",
            "python tools/checks/other.py",
            "",
        ):
            with self.subTest(cmd=cmd):
                self.assertEqual(ids(check(AGENT, cmd)), ["A01"])

    def test_chaining_and_redirect_blocked(self):
        for cmd in (
            "git diff; rm a.md",
            "git diff && git commit -m x",
            "git status || git push",
            "git diff | tee a.md",
            "git diff > a.md",
            "git show HEAD:a.md 2>&1",
            "git log $(rm a.md)",
            "git log `rm a.md`",
            "git diff\nrm a.md",
            "git diff &",
        ):
            with self.subTest(cmd=cmd):
                self.assertEqual(ids(check(AGENT, cmd)), ["A01"])

    def test_write_option_blocked(self):
        for cmd in ("git diff --output=a.patch", "git log --output a.txt"):
            with self.subTest(cmd=cmd):
                self.assertEqual(ids(check(AGENT, cmd)), ["A01"])

    def test_absolute_path_to_repo_check_script_passes(self):
        forward = REPO_CHECK_SCRIPT.replace("\\", "/")
        paths = [forward, REPO_CHECK_SCRIPT, forward.replace("/checks/check.py", "/checks/../checks/check.py")]
        if os.name == "nt":  # Git Bash 형식: C:/a → /c/a
            paths.append("/" + forward[0].lower() + forward[2:])
        for path in paths:
            with self.subTest(path=path):
                self.assertEqual(check(AGENT, f"python '{path}' docs/00-overview.md"), [])

    def test_absolute_path_to_other_check_script_blocked(self):
        other = os.path.join(tempfile.gettempdir(), "tools", "checks", "check.py").replace("\\", "/")
        for cmd in (f"python '{other}' a.md", "python /tools/checks/check.py a.md"):
            with self.subTest(cmd=cmd):
                self.assertEqual(ids(check(AGENT, cmd)), ["A01"])

    def test_unclosed_quote_blocked(self):
        self.assertEqual(ids(check(AGENT, "git log --grep='x")), ["A01"])


if __name__ == "__main__":
    unittest.main()
