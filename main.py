from __future__ import annotations

import argparse
import sys
from pathlib import Path

from agent_loop import AgentLoop


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Coverage-driven DeepSeek agent harness for CSIT5100 Assignment 1 Task 4."
    )
    parser.add_argument(
        "--project-root",
        type=Path,
        required=True,
        help="Eclipse project containing src/, test/, and lib/.",
    )
    parser.add_argument(
        "--iterations",
        type=int,
        default=5,
        help="Number of improvement iterations after the baseline (minimum 5).",
    )
    parser.add_argument(
        "--max-tool-calls",
        type=int,
        default=16,
        help="Maximum backend tool calls in one baseline/iteration phase.",
    )
    parser.add_argument(
        "--max-failed-runs",
        type=int,
        default=3,
        help="Maximum failed compile/test/coverage attempts in one phase.",
    )
    parser.add_argument(
        "--reset-tests",
        action="store_true",
        help="Replace Task4AgentTest.java with an empty skeleton before baseline generation.",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    try:
        loop = AgentLoop(
            project_root=args.project_root,
            iterations=args.iterations,
            max_tool_calls_per_phase=args.max_tool_calls,
            max_failed_runs_per_phase=args.max_failed_runs,
            reset_tests=args.reset_tests,
        )
        run_directory = loop.run()
    except (OSError, RuntimeError, ValueError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(f"\nCompleted. Review records in: {run_directory}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

