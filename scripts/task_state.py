#!/usr/bin/env python3
"""Track BE task evidence while keeping the master-plan checklist in sync."""

import argparse
import datetime as dt
import json
import re
import subprocess
import sys
from pathlib import Path

from task_review import validate_review

ROOT = Path(__file__).resolve().parents[1]
PLAN = ROOT / "docs" / "BE_JAVA_MASTER_PLAN.md"
STATE = ROOT / ".agent-state" / "tasks.json"
TASK_LINE = re.compile(r"^- \[([ x])\] (BE-\d{3}) (.+)$", re.MULTILINE)


def plan_tasks():
    return {match.group(2): match.group(3) for match in TASK_LINE.finditer(PLAN.read_text())}


def load_state():
    data = json.loads(STATE.read_text())
    if not isinstance(data, dict):
        raise ValueError("Task state must be a JSON object")
    return data


def save_state(data):
    temp = STATE.with_suffix(".json.tmp")
    temp.write_text(json.dumps(data, indent=2, ensure_ascii=False, sort_keys=True) + "\n")
    temp.replace(STATE)


def check_task(task_id, tasks):
    if task_id not in tasks:
        raise ValueError(f"Unknown BE task: {task_id}")


def timestamp():
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


def set_checkbox(task_id, checked):
    content = PLAN.read_text()
    pattern = re.compile(rf"^(- \[)[ x](\] {re.escape(task_id)} .+)$", re.MULTILINE)
    updated, count = pattern.subn(lambda m: m.group(1) + ("x" if checked else " ") + m.group(2), content)
    if count != 1:
        raise ValueError(f"Expected one checklist entry for {task_id}, found {count}")
    PLAN.write_text(updated)


def verify_commit(commit):
    result = subprocess.run(
        ["git", "cat-file", "-e", f"{commit}^{{commit}}"], cwd=ROOT, capture_output=True, text=True
    )
    if result.returncode:
        raise ValueError("Commit does not exist in this Git repository")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("list", help="List every BE task and its current status")
    for name in ("show", "start", "block", "done", "reopen"):
        cmd = commands.add_parser(name)
        cmd.add_argument("task_id", help="BE-NNN")
        if name == "block":
            cmd.add_argument("--reason", required=True)
        if name == "done":
            cmd.add_argument("--commit", required=True)
            cmd.add_argument("--test", action="append", required=True, help="Real command run; repeatable")
            cmd.add_argument("--result", required=True, help="Actual test outcome")
            cmd.add_argument("--evidence", required=True, help="Existing evidence file in repository")
    args = parser.parse_args()
    tasks = plan_tasks()
    state = load_state()
    if args.command == "list":
        for task_id, title in tasks.items():
            print(f"{task_id}\t{state.get(task_id, {}).get('status', 'todo')}\t{title}")
        return
    check_task(args.task_id, tasks)
    if args.command == "show":
        print(json.dumps({"id": args.task_id, "title": tasks[args.task_id], **state.get(args.task_id, {"status": "todo"})}, indent=2, ensure_ascii=False))
        return
    current = state.get(args.task_id, {}).get("status", "todo")
    if args.command == "start":
        if current == "done":
            raise ValueError("Reopen a completed task before starting it")
        state[args.task_id] = {"status": "in_progress", "updated_at": timestamp()}
    elif args.command == "block":
        if current == "done":
            raise ValueError("Reopen a completed task before blocking it")
        if not args.reason.strip():
            raise ValueError("Block reason cannot be empty")
        state[args.task_id] = {"status": "blocked", "reason": args.reason.strip(), "updated_at": timestamp()}
    elif args.command == "done":
        if not args.result.strip() or any(not test.strip() for test in args.test):
            raise ValueError("Test commands and result cannot be empty")
        review_errors = validate_review(ROOT, args.task_id)
        if review_errors:
            raise ValueError("; ".join(review_errors))
        evidence = (ROOT / args.evidence).resolve()
        if not evidence.is_relative_to(ROOT) or not evidence.is_file():
            raise ValueError("Evidence must be an existing file within this repository")
        verify_commit(args.commit)
        state[args.task_id] = {
            "status": "done", "commit": args.commit, "tests": args.test,
            "result": args.result.strip(), "evidence": str(evidence.relative_to(ROOT)),
            "updated_at": timestamp(),
        }
        set_checkbox(args.task_id, True)
    elif args.command == "reopen":
        state[args.task_id] = {"status": "todo", "updated_at": timestamp()}
        set_checkbox(args.task_id, False)
    save_state(state)
    print(f"{args.task_id}: {state[args.task_id]['status']}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, json.JSONDecodeError) as error:
        print(f"error: {error}", file=sys.stderr)
        sys.exit(1)
