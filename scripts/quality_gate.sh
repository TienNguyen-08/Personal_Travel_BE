#!/usr/bin/env bash
set -euo pipefail
repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
python3 "$repo_root/scripts/validate_agent_setup.py"
python3 -m unittest discover -s "$repo_root/scripts" -p 'test_*.py'
if [[ -f "$repo_root/backend-java/gradlew" ]]; then
  bash "$repo_root/backend-java/gradlew" -p "$repo_root/backend-java" clean check
else
  echo "Java stage skipped: backend-java/gradlew does not exist yet"
fi
