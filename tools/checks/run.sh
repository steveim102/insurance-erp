#!/bin/sh
# Python 3.9 이상을 찾아 check.py를 실행한다. Git pre-commit과 Claude Code hook이 함께 쓴다.
# (Windows Git Bash: python, Rocky Linux: python3)
dir=$(cd "$(dirname "$0")" && pwd)
for py in python3 python; do
  if "$py" -c 'import sys; sys.exit(0 if sys.version_info >= (3, 9) else 1)' >/dev/null 2>&1; then
    exec "$py" "$dir/check.py" "$@"
  fi
done
echo "[checks] Python 3.9 이상을 찾지 못해 검사를 건너뜁니다. build에서 다시 검사합니다." >&2
exit 0
