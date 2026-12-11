from __future__ import annotations

import csv
import json
import os
import shutil
import time
from datetime import datetime
from pathlib import Path
from typing import Any

from openai import APIConnectionError, APITimeoutError, InternalServerError, OpenAI

from tool_interface import ToolInterface, json_tool_result


SYSTEM_PROMPT = """You are the backend testing agent inside a controlled coverage-driven harness.
Your only objective is to create a correct JUnit 5 suite in Task4AgentTest.java that improves
line and branch coverage of ToolBox.java.

Mandatory rules:
1. Use only the provided tools. Never ask the human to copy code or run a command.
2. Never modify ToolBox.java. The only writable project file is Task4AgentTest.java.
3. Use ordinary @Test methods and JUnit 5 assertions. Do not use parameterized, repeated, or
   dynamic tests. Do not use ToolBoxRef.
4. Preserve useful passing tests. Add targeted tests for missed or partially covered branches.
5. Keep at most 100 tests and at most 20,000 bytecode instructions.
6. Tests must be deterministic, independent, and free of filesystem mutation, network access,
   process execution, sleeps, and environment-dependent assumptions.
7. Read the relevant ToolBox.java ranges before guessing expected behavior. Use method comments
   as the primary behavioral specification.
8. After writing the complete test source, call run_tests_and_coverage. If compilation or tests
   fail, use the returned diagnostics to repair the suite and run it again.
9. A phase is not complete until run_tests_and_coverage returns ok=true.
10. Do not merely describe code in chat. Perform the work through tools.

Tool protocol:
- Every reply must contain exactly one JSON object and no Markdown or explanation.
- The object format is {"action":"TOOL_NAME","arguments":{...}}.
- Available action names are read_toolbox_source, read_current_tests, write_task4_tests,
  and run_tests_and_coverage.
- For write_task4_tests, arguments must contain java_source with the complete Java source.
- Tool results will be returned in the next user message. Choose the next action from that result.
"""


class AgentLoop:
    MODEL = "deepseek-flash"

    def __init__(
        self,
        project_root: str | Path,
        iterations: int = 5,
        max_tool_calls_per_phase: int = 16,
        max_failed_runs_per_phase: int = 3,
        reset_tests: bool = False,
    ):
        if iterations < 5:
            raise ValueError("The assignment requires at least five complete improvement iterations.")
        api_key = os.environ.get("COURSE_LLM_API_KEY")
        if not api_key:
            raise RuntimeError("COURSE_LLM_API_KEY is not set in the current environment.")
        base_url = os.environ.get("COURSE_LLM_BASE_URL")
        if not base_url:
            raise RuntimeError("COURSE_LLM_BASE_URL is not set in the current environment.")

        self.project_root = Path(project_root).expanduser().resolve()
        timestamp = datetime.now().astimezone().strftime("run_%Y%m%d_%H%M%S")
        self.run_directory = self.project_root / "task4_records" / timestamp
        self.run_directory.mkdir(parents=True, exist_ok=False)

        self.iterations = iterations
        self.max_tool_calls_per_phase = max_tool_calls_per_phase
        self.max_failed_runs_per_phase = max_failed_runs_per_phase
        self.client = OpenAI(
            api_key=api_key,
            base_url=base_url.rstrip("/"),
            timeout=300.0,
            max_retries=0,
        )
        self.base_url = base_url.rstrip("/")
        self.tools = ToolInterface(self.project_root, self.run_directory)
        self.coverage_csv = self.run_directory / "coverage.csv"

        if reset_tests or not self.tools.test_file.exists():
            self.tools.test_file.parent.mkdir(parents=True, exist_ok=True)
            self.tools.test_file.write_text(self._empty_test_skeleton(), encoding="utf-8", newline="\n")

        self._write_manifest()

    def run(self) -> Path:
        print(f"Run records: {self.run_directory}")
        print(f"Backend model: {self.MODEL} (sampling/reasoning settings omitted; provider defaults used)")
        print(f"Course API: {self.base_url} (API key is read only from the environment)")

        baseline_prompt = """Create the initial agent-generated test suite that will serve as the
coverage baseline. Systematically inspect ToolBox.java in several ranges, select a broad set of
public methods and boundary cases, write a complete Task4AgentTest.java, and run tests and
coverage. Aim for a useful baseline, but keep enough test budget for later iterations."""

        baseline = self._run_phase("baseline", 0, baseline_prompt, allow_rollback=False)
        previous = baseline

        for iteration in range(1, self.iterations + 1):
            if self._is_full_coverage(previous):
                print("Both line and branch coverage reached 100%; stopping early as allowed.")
                break

            coverage = previous["result"]["coverage"]
            target_lines = coverage["uncovered_or_partial_lines"][:80]
            prompt = f"""This is improvement iteration {iteration} of {self.iterations}.

Previous coverage:
- line: {coverage['line']['covered']}/{coverage['line']['total']} = {coverage['line']['percent']}%
- branch: {coverage['branch']['covered']}/{coverage['branch']['total']} = {coverage['branch']['percent']}%
- current tests: {previous['result']['test_count']}
- current bytecode instructions: {previous['result']['instruction_count']}

Highest-priority missed or partially covered source lines from JaCoCo:
{json.dumps(target_lines, ensure_ascii=False)}

Read the current tests and relevant ToolBox.java ranges. Preserve valid existing tests, add or
revise targeted tests that exercise new paths, then write the complete test file and run tests and
coverage. A zero or negative coverage change must still be measured and recorded; do not invent
results."""
            previous = self._run_phase(f"iteration_{iteration}", iteration, prompt, allow_rollback=True)

        final_copy = self.run_directory / "Task4AgentTest_final.java"
        shutil.copy2(self.tools.test_file, final_copy)
        print(f"Final generated tests: {self.tools.test_file}")
        print(f"Coverage records: {self.coverage_csv}")
        return self.run_directory

    def _run_phase(
        self,
        phase: str,
        iteration: int,
        user_prompt: str,
        allow_rollback: bool,
    ) -> dict[str, Any]:
        print(f"\n=== {phase} ===")
        before_source = self.tools.current_test_source()
        input_items: list[Any] = [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": user_prompt},
        ]
        transcript: list[dict[str, Any]] = []
        tool_call_count = 0
        failed_runs = 0
        api_turns = 0
        transient_api_errors = 0
        successful_result: dict[str, Any] | None = None
        provider_models: list[str] = []

        while tool_call_count < self.max_tool_calls_per_phase and api_turns < 20:
            api_turns += 1
            try:
                response = self.client.responses.create(
                    model=self.MODEL,
                    input=input_items,
                    stream=False,
                    store=False,
                )
            except (APIConnectionError, APITimeoutError, InternalServerError) as exc:
                transient_api_errors += 1
                transcript.append(
                    {
                        "kind": "transient_api_error",
                        "attempt": transient_api_errors,
                        "error_type": type(exc).__name__,
                        "error": str(exc),
                    }
                )
                print(
                    f"{phase}: transient API error {transient_api_errors}/5: "
                    f"{type(exc).__name__}; retrying"
                )
                if transient_api_errors >= 5:
                    break
                time.sleep(min(10 * transient_api_errors, 30))
                continue
            provider_models.append(response.model)
            response_dump = response.model_dump(exclude_none=True)
            transcript.append(
                {
                    "kind": "assistant",
                    "response_id": response.id,
                    "provider_model": response.model,
                    "usage": response.usage.model_dump() if response.usage else None,
                    "response": response_dump,
                }
            )
            response_text = response.output_text or ""
            input_items.append({"role": "assistant", "content": response_text})

            try:
                action = self._parse_json_action(response_text)
            except (json.JSONDecodeError, ValueError) as exc:
                transcript.append(
                    {
                        "kind": "invalid_action",
                        "error": str(exc),
                        "response_text": response_text,
                    }
                )
                input_items.append(
                    {
                        "role": "user",
                        "content": (
                            "Your previous response was not one valid JSON action object. "
                            "Return exactly one object in the required format, without Markdown."
                        ),
                    }
                )
                continue

            tool_call_count += 1
            name = action["action"]
            arguments = action["arguments"]
            result = self.tools.dispatch(name, arguments)

            transcript.append(
                {
                    "kind": "tool",
                    "name": name,
                    "arguments": arguments,
                    "result": result,
                }
            )
            input_items.append(
                {
                    "role": "user",
                    "content": (
                        f"TOOL_RESULT for {name}:\n{json_tool_result(result)}\n"
                        "Return exactly one JSON action for the next step."
                    ),
                }
            )

            if name == "run_tests_and_coverage":
                if result.get("ok"):
                    successful_result = result
                else:
                    failed_runs += 1

            if successful_result is not None or failed_runs >= self.max_failed_runs_per_phase:
                break

        rolled_back = False
        if successful_result is None:
            if not allow_rollback:
                self._save_failed_phase(phase, user_prompt, transcript)
                raise RuntimeError(
                    f"{phase} failed to produce a compiling, passing suite with coverage. "
                    f"Inspect {self.run_directory / (phase + '_failed.json')} and rerun."
                )

            # A failed improvement attempt is restored to the last passing suite,
            # then measured and recorded as an unchanged complete iteration.
            self.tools.restore_tests(before_source)
            successful_result = self.tools.run_tests_and_coverage()
            rolled_back = True
            if not successful_result.get("ok"):
                self._save_failed_phase(phase, user_prompt, transcript)
                raise RuntimeError(f"Rollback coverage run also failed during {phase}: {successful_result}")

        after_source = self.tools.current_test_source()
        record = {
            "phase": phase,
            "iteration": iteration,
            "timestamp": datetime.now().astimezone().isoformat(),
            "requested_model": self.MODEL,
            "provider_models": sorted(set(provider_models)),
            "tool_call_count": tool_call_count,
            "failed_coverage_runs": failed_runs,
            "rolled_back": rolled_back,
            "test_source_changed": before_source != after_source,
            "prompt": user_prompt,
            "result": successful_result,
            "transcript": transcript,
        }
        self._save_phase_record(record)
        self._append_coverage_csv(record)
        self._copy_latest_coverage_files(phase)
        shutil.copy2(self.tools.test_file, self.run_directory / f"Task4AgentTest_{phase}.java")

        line = successful_result["coverage"]["line"]["percent"]
        branch = successful_result["coverage"]["branch"]["percent"]
        print(
            f"{phase}: line={line:.4f}% branch={branch:.4f}% "
            f"tests={successful_result['test_count']} instructions={successful_result['instruction_count']} "
            f"rollback={rolled_back}"
        )
        return record

    def _append_coverage_csv(self, record: dict[str, Any]) -> None:
        result = record["result"]
        line = result["coverage"]["line"]
        branch = result["coverage"]["branch"]
        row = {
            "iteration": record["iteration"],
            "phase": record["phase"],
            "line_covered": line["covered"],
            "line_missed": line["missed"],
            "line_total": line["total"],
            "line_percent": line["percent"],
            "branch_covered": branch["covered"],
            "branch_missed": branch["missed"],
            "branch_total": branch["total"],
            "branch_percent": branch["percent"],
            "test_count": result["test_count"],
            "instruction_count": result["instruction_count"],
            "rolled_back": record["rolled_back"],
            "test_source_changed": record["test_source_changed"],
        }
        fieldnames = list(row)
        new_file = not self.coverage_csv.exists()
        with self.coverage_csv.open("a", encoding="utf-8", newline="") as stream:
            writer = csv.DictWriter(stream, fieldnames=fieldnames)
            if new_file:
                writer.writeheader()
            writer.writerow(row)

    def _save_phase_record(self, record: dict[str, Any]) -> None:
        path = self.run_directory / f"{record['phase']}.json"
        path.write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")

    def _save_failed_phase(
        self, phase: str, prompt: str, transcript: list[dict[str, Any]]
    ) -> None:
        path = self.run_directory / f"{phase}_failed.json"
        payload = {
            "phase": phase,
            "timestamp": datetime.now().astimezone().isoformat(),
            "prompt": prompt,
            "transcript": transcript,
        }
        path.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")

    def _copy_latest_coverage_files(self, phase: str) -> None:
        for suffix in ("xml", "csv", "exec"):
            source = self.run_directory / f"latest_jacoco.{suffix}"
            if source.exists():
                shutil.copy2(source, self.run_directory / f"{phase}_jacoco.{suffix}")

    def _write_manifest(self) -> None:
        manifest = {
            "created_at": datetime.now().astimezone().isoformat(),
            "project_root": str(self.project_root),
            "requested_model": self.MODEL,
            "api_base_url": self.base_url,
            "api_protocol": "OpenAI Responses (JSON action loop)",
            "provider_default_settings": True,
            "iterations_requested": self.iterations,
            "max_tool_calls_per_phase": self.max_tool_calls_per_phase,
            "max_failed_runs_per_phase": self.max_failed_runs_per_phase,
            "max_tests": ToolInterface.MAX_TESTS,
            "max_bytecode_instructions": ToolInterface.MAX_BYTECODE_INSTRUCTIONS,
            "writable_project_file": str(self.tools.test_file),
        }
        (self.run_directory / "run_manifest.json").write_text(
            json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8"
        )

    @staticmethod
    def _is_full_coverage(record: dict[str, Any]) -> bool:
        coverage = record["result"]["coverage"]
        return coverage["line"]["percent"] >= 100.0 and coverage["branch"]["percent"] >= 100.0

    @staticmethod
    def _parse_json_action(text: str) -> dict[str, Any]:
        candidate = text.strip()
        if candidate.startswith("```") and candidate.endswith("```"):
            first_newline = candidate.find("\n")
            candidate = candidate[first_newline + 1 : -3].strip()
        try:
            payload = json.loads(candidate)
        except json.JSONDecodeError:
            start = candidate.find("{")
            end = candidate.rfind("}")
            if start < 0 or end < start:
                raise
            payload = json.loads(candidate[start : end + 1])
        if not isinstance(payload, dict):
            raise ValueError("The action payload must be a JSON object.")
        action = payload.get("action")
        arguments = payload.get("arguments", {})
        if not isinstance(action, str) or not action:
            raise ValueError("The action payload needs a non-empty string action.")
        if not isinstance(arguments, dict):
            raise ValueError("The action arguments must be a JSON object.")
        return {"action": action, "arguments": arguments}

    @staticmethod
    def _empty_test_skeleton() -> str:
        return """import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class Task4AgentTest {
}
"""

