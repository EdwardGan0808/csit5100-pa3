from __future__ import annotations

import hashlib
import json
import os
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any


class HarnessError(RuntimeError):
    """Raised when a harness safety check or local tool operation fails."""


class ToolInterface:
    """
    Controlled interface exposed to the backend LLM.

    The model can read ToolBox.java and Task4AgentTest.java, replace only
    Task4AgentTest.java, and run a fixed compile/test/coverage pipeline.  It
    never receives an arbitrary shell-command tool.
    """

    MAX_TESTS = 100
    MAX_BYTECODE_INSTRUCTIONS = 20_000
    MAX_READ_LINES = 600
    MAX_JAVA_SOURCE_CHARS = 300_000
    COMMAND_TIMEOUT_SECONDS = 180

    _PROHIBITED_TEST_PATTERNS = {
        "process creation": r"\bProcessBuilder\b|\bRuntime\.getRuntime\s*\(",
        "filesystem mutation": (
            r"\bFileOutputStream\b|\bFileWriter\b|"
            r"\bFiles\.(?:write|delete|move|copy|create)\w*\s*\("
        ),
        "network access": r"\bSocket\b|\bServerSocket\b|\bHttpClient\b|\bURLConnection\b",
        "reference implementation": r"\bToolBoxRef\b",
        "non-countable JUnit tests": r"@(ParameterizedTest|RepeatedTest|TestFactory)\b",
    }

    def __init__(self, project_root: str | Path, run_directory: str | Path):
        self.project_root = Path(project_root).expanduser().resolve()
        self.run_directory = Path(run_directory).expanduser().resolve()
        self.source_file = (self.project_root / "src" / "ToolBox.java").resolve()
        self.test_file = (self.project_root / "test" / "Task4AgentTest.java").resolve()
        self.lib_directory = (self.project_root / "lib").resolve()
        self.build_directory = (self.project_root / "task4_build").resolve()

        self.junit_jar = self.lib_directory / "junit-platform-console-standalone-1.10.0.jar"
        self.jacoco_agent_jar = self.lib_directory / "jacocoagent.jar"
        self.jacoco_cli_jar = self.lib_directory / "jacococli.jar"

        self._assert_required_layout()
        self._assert_safe_target(self.test_file)
        self.run_directory.mkdir(parents=True, exist_ok=True)
        self.test_file.parent.mkdir(parents=True, exist_ok=True)
        self._original_source_hash = self._sha256(self.source_file)

        self.java = self._find_java_tool("java")
        self.javac = self._find_java_tool("javac")
        self.javap = self._find_java_tool("javap")

    # ------------------------------------------------------------------
    # Public tools exposed to the LLM
    # ------------------------------------------------------------------

    def read_toolbox_source(self, start_line: int = 1, end_line: int = 400) -> dict[str, Any]:
        self._assert_source_unchanged()
        return self._read_numbered_lines(self.source_file, start_line, end_line)

    def read_current_tests(self, start_line: int = 1, end_line: int = 500) -> dict[str, Any]:
        if not self.test_file.exists():
            return {
                "ok": True,
                "path": str(self.test_file),
                "start_line": 1,
                "end_line": 0,
                "total_lines": 0,
                "content": "",
            }
        return self._read_numbered_lines(self.test_file, start_line, end_line)

    def write_task4_tests(self, java_source: str) -> dict[str, Any]:
        self._assert_source_unchanged()
        self._assert_safe_target(self.test_file)

        source = self._strip_markdown_fence(java_source).replace("\r\n", "\n").strip() + "\n"
        if len(source) > self.MAX_JAVA_SOURCE_CHARS:
            raise HarnessError(
                f"Task4AgentTest.java is too large: {len(source)} characters; "
                f"limit is {self.MAX_JAVA_SOURCE_CHARS}."
            )
        if re.search(r"(?m)^\s*package\s+", source):
            raise HarnessError("Do not add a package declaration; ToolBox is in the default package.")
        if not re.search(r"\b(?:public\s+)?class\s+Task4AgentTest\b", source):
            raise HarnessError("The source must declare class Task4AgentTest.")
        if "org.junit.jupiter.api.Test" not in source:
            raise HarnessError("The suite must import JUnit 5 org.junit.jupiter.api.Test.")

        test_count = self.count_tests_in_source(source)
        if test_count < 1:
            raise HarnessError("The generated suite must contain at least one @Test method.")
        if test_count > self.MAX_TESTS:
            raise HarnessError(f"The suite contains {test_count} tests; the maximum is {self.MAX_TESTS}.")
        if not re.search(r"\bassert\w*\s*\(", source):
            raise HarnessError("The generated suite must contain appropriate JUnit assertions.")

        for label, pattern in self._PROHIBITED_TEST_PATTERNS.items():
            if re.search(pattern, source):
                raise HarnessError(f"Rejected generated test source because it uses {label}.")

        self.test_file.write_text(source, encoding="utf-8", newline="\n")
        self._assert_source_unchanged()
        return {
            "ok": True,
            "path": str(self.test_file),
            "test_count": test_count,
            "line_count": len(source.splitlines()),
            "sha256": hashlib.sha256(source.encode("utf-8")).hexdigest(),
        }

    def run_tests_and_coverage(self) -> dict[str, Any]:
        """Compile the generated suite, run it, and report JaCoCo feedback."""
        self._assert_source_unchanged()
        if not self.test_file.exists():
            return {"ok": False, "stage": "validation", "error": "Task4AgentTest.java does not exist."}

        source = self.test_file.read_text(encoding="utf-8")
        test_count = self.count_tests_in_source(source)
        if test_count < 1 or test_count > self.MAX_TESTS:
            return {
                "ok": False,
                "stage": "validation",
                "error": f"Test count {test_count} is outside the allowed range 1..{self.MAX_TESTS}.",
            }

        self._prepare_build_directory()
        compile_result = self._run_command(
            [
                self.javac,
                "-encoding",
                "UTF-8",
                "-cp",
                str(self.junit_jar),
                "-d",
                str(self.build_directory),
                str(self.source_file),
                str(self.test_file),
            ]
        )
        if compile_result["returncode"] != 0:
            return {
                "ok": False,
                "stage": "compile",
                "test_count": test_count,
                "command": compile_result["display_command"],
                "stdout": compile_result["stdout"],
                "stderr": compile_result["stderr"],
            }

        instruction_count = self._count_bytecode_instructions()
        if instruction_count > self.MAX_BYTECODE_INSTRUCTIONS:
            return {
                "ok": False,
                "stage": "instruction_limit",
                "test_count": test_count,
                "instruction_count": instruction_count,
                "error": (
                    f"Generated test bytecode contains {instruction_count} instructions; "
                    f"the maximum is {self.MAX_BYTECODE_INSTRUCTIONS}."
                ),
            }

        jacoco_exec = self.run_directory / "latest_jacoco.exec"
        jacoco_xml = self.run_directory / "latest_jacoco.xml"
        jacoco_csv = self.run_directory / "latest_jacoco.csv"
        for path in (jacoco_exec, jacoco_xml, jacoco_csv):
            path.unlink(missing_ok=True)

        java_agent = (
            f"-javaagent:{self.jacoco_agent_jar}="
            f"destfile={jacoco_exec},append=false,includes=ToolBox"
        )
        test_result = self._run_command(
            [
                self.java,
                java_agent,
                "-jar",
                str(self.junit_jar),
                "execute",
                "--class-path",
                str(self.build_directory),
                "--select-class",
                "Task4AgentTest",
                "--details",
                "summary",
                "--disable-ansi-colors",
                "--fail-if-no-tests",
            ]
        )
        if test_result["returncode"] != 0:
            return {
                "ok": False,
                "stage": "test",
                "test_count": test_count,
                "instruction_count": instruction_count,
                "command": test_result["display_command"],
                "stdout": test_result["stdout"],
                "stderr": test_result["stderr"],
            }
        if not jacoco_exec.exists():
            return {
                "ok": False,
                "stage": "coverage",
                "error": "JUnit passed, but JaCoCo did not create latest_jacoco.exec.",
            }

        report_result = self._run_command(
            [
                self.java,
                "-jar",
                str(self.jacoco_cli_jar),
                "report",
                str(jacoco_exec),
                "--classfiles",
                str(self.build_directory / "ToolBox.class"),
                "--sourcefiles",
                str(self.project_root / "src"),
                "--xml",
                str(jacoco_xml),
                "--csv",
                str(jacoco_csv),
            ]
        )
        if report_result["returncode"] != 0 or not jacoco_xml.exists():
            return {
                "ok": False,
                "stage": "coverage_report",
                "command": report_result["display_command"],
                "stdout": report_result["stdout"],
                "stderr": report_result["stderr"],
            }

        coverage = self._parse_jacoco_xml(jacoco_xml)
        self._assert_source_unchanged()
        return {
            "ok": True,
            "stage": "complete",
            "test_count": test_count,
            "instruction_count": instruction_count,
            "coverage": coverage,
            "junit_summary": self._truncate(test_result["stdout"], 8_000),
            "coverage_xml": str(jacoco_xml),
            "coverage_csv": str(jacoco_csv),
        }

    # ------------------------------------------------------------------
    # Tool schemas and dispatch
    # ------------------------------------------------------------------

    @classmethod
    def tool_definitions(cls) -> list[dict[str, Any]]:
        return [
            {
                "type": "function",
                "function": {
                    "name": "read_toolbox_source",
                    "description": (
                        "Read a numbered range of ToolBox.java. At most 600 lines per call. "
                        "Use this to understand public methods and uncovered lines."
                    ),
                    "parameters": {
                        "type": "object",
                        "properties": {
                            "start_line": {"type": "integer", "minimum": 1},
                            "end_line": {"type": "integer", "minimum": 1},
                        },
                        "required": ["start_line", "end_line"],
                        "additionalProperties": False,
                    },
                },
            },
            {
                "type": "function",
                "function": {
                    "name": "read_current_tests",
                    "description": "Read a numbered range of the current Task4AgentTest.java.",
                    "parameters": {
                        "type": "object",
                        "properties": {
                            "start_line": {"type": "integer", "minimum": 1},
                            "end_line": {"type": "integer", "minimum": 1},
                        },
                        "required": ["start_line", "end_line"],
                        "additionalProperties": False,
                    },
                },
            },
            {
                "type": "function",
                "function": {
                    "name": "write_task4_tests",
                    "description": (
                        "Replace test/Task4AgentTest.java with a complete JUnit 5 source file. "
                        "This is the only writable project file."
                    ),
                    "parameters": {
                        "type": "object",
                        "properties": {
                            "java_source": {
                                "type": "string",
                                "description": "Complete Java source, not a patch.",
                            }
                        },
                        "required": ["java_source"],
                        "additionalProperties": False,
                    },
                },
            },
            {
                "type": "function",
                "function": {
                    "name": "run_tests_and_coverage",
                    "description": (
                        "Compile ToolBox.java and Task4AgentTest.java, enforce the instruction "
                        "limit, run JUnit, and return JaCoCo line/branch coverage plus missed lines."
                    ),
                    "parameters": {
                        "type": "object",
                        "properties": {},
                        "additionalProperties": False,
                    },
                },
            },
        ]

    @classmethod
    def responses_tool_definitions(cls) -> list[dict[str, Any]]:
        """Convert Chat Completions function tools to Responses API tools."""
        converted: list[dict[str, Any]] = []
        for tool in cls.tool_definitions():
            function = tool["function"]
            converted.append(
                {
                    "type": "function",
                    "name": function["name"],
                    "description": function["description"],
                    "parameters": function["parameters"],
                    "strict": False,
                }
            )
        return converted

    def dispatch(self, tool_name: str, arguments: dict[str, Any]) -> dict[str, Any]:
        try:
            if tool_name == "read_toolbox_source":
                return self.read_toolbox_source(**arguments)
            if tool_name == "read_current_tests":
                return self.read_current_tests(**arguments)
            if tool_name == "write_task4_tests":
                return self.write_task4_tests(**arguments)
            if tool_name == "run_tests_and_coverage":
                return self.run_tests_and_coverage()
            return {"ok": False, "stage": "dispatch", "error": f"Unknown tool: {tool_name}"}
        except (HarnessError, OSError, ValueError, ET.ParseError) as exc:
            return {
                "ok": False,
                "stage": "tool_error",
                "tool": tool_name,
                "error": f"{type(exc).__name__}: {exc}",
            }

    # ------------------------------------------------------------------
    # Validation and local execution helpers
    # ------------------------------------------------------------------

    @staticmethod
    def count_tests_in_source(source: str) -> int:
        return len(re.findall(r"(?m)^\s*@Test\b", source))

    def restore_tests(self, source: str) -> None:
        self._assert_safe_target(self.test_file)
        self.test_file.write_text(source, encoding="utf-8", newline="\n")

    def current_test_source(self) -> str:
        return self.test_file.read_text(encoding="utf-8") if self.test_file.exists() else ""

    def _assert_required_layout(self) -> None:
        required = [
            self.source_file,
            self.junit_jar,
            self.jacoco_agent_jar,
            self.jacoco_cli_jar,
        ]
        missing = [str(path) for path in required if not path.is_file()]
        if missing:
            raise HarnessError("Missing required project files:\n" + "\n".join(missing))

    def _assert_safe_target(self, target: Path) -> None:
        expected = (self.project_root / "test" / "Task4AgentTest.java").resolve()
        if target.resolve() != expected:
            raise HarnessError(f"Write rejected: {target} is not the allowed test file.")
        try:
            target.resolve().relative_to(self.project_root)
        except ValueError as exc:
            raise HarnessError("The allowed test path resolves outside the project root.") from exc

    def _assert_source_unchanged(self) -> None:
        current = self._sha256(self.source_file)
        if current != self._original_source_hash:
            raise HarnessError(
                "ToolBox.java changed during the run. Stop immediately and restore the original source."
            )

    def _prepare_build_directory(self) -> None:
        expected = (self.project_root / "task4_build").resolve()
        if self.build_directory != expected or self.build_directory.parent != self.project_root:
            raise HarnessError("Unsafe build-directory path.")
        if self.build_directory.exists():
            shutil.rmtree(self.build_directory)
        self.build_directory.mkdir(parents=True, exist_ok=True)

    def _find_java_tool(self, name: str) -> str:
        executable = f"{name}.exe" if os.name == "nt" else name
        java_home = os.environ.get("JAVA_HOME")
        if java_home:
            candidate = Path(java_home) / "bin" / executable
            if candidate.is_file():
                return str(candidate.resolve())
        found = shutil.which(name)
        if found:
            return str(Path(found).resolve())
        raise HarnessError(
            f"Cannot find {name}. Set JAVA_HOME to a JDK 17 installation before running the harness."
        )

    def _run_command(self, command: list[str], output_limit: int = 14_000) -> dict[str, Any]:
        try:
            completed = subprocess.run(
                command,
                cwd=self.project_root,
                capture_output=True,
                text=True,
                encoding="utf-8",
                errors="replace",
                timeout=self.COMMAND_TIMEOUT_SECONDS,
                check=False,
            )
            return {
                "returncode": completed.returncode,
                "stdout": self._truncate(completed.stdout, output_limit),
                "stderr": self._truncate(completed.stderr, output_limit),
                "display_command": subprocess.list2cmdline(command),
            }
        except subprocess.TimeoutExpired as exc:
            return {
                "returncode": -1,
                "stdout": self._truncate(exc.stdout or "", 14_000),
                "stderr": f"Command timed out after {self.COMMAND_TIMEOUT_SECONDS} seconds.",
                "display_command": subprocess.list2cmdline(command),
            }

    def _count_bytecode_instructions(self) -> int:
        class_files = sorted(self.build_directory.glob("Task4AgentTest*.class"))
        if not class_files:
            raise HarnessError("No compiled Task4AgentTest class files were found.")

        total = 0
        for class_file in class_files:
            # Default-package class names are the stems, including $ for nested classes.
            result = self._run_command(
                [
                    self.javap,
                    "-classpath",
                    str(self.build_directory),
                    "-c",
                    "-p",
                    class_file.stem,
                ],
                output_limit=2_000_000,
            )
            if result["returncode"] != 0:
                raise HarnessError(
                    f"javap failed while counting {class_file.name}: " + result["stderr"]
                )
            total += len(re.findall(r"(?m)^\s*\d+:\s+\w+", result["stdout"]))
        return total

    def _parse_jacoco_xml(self, xml_path: Path) -> dict[str, Any]:
        root = ET.parse(xml_path).getroot()

        def root_counter(counter_type: str) -> tuple[int, int]:
            node = root.find(f"counter[@type='{counter_type}']")
            if node is None:
                return 0, 0
            return int(node.attrib["missed"]), int(node.attrib["covered"])

        line_missed, line_covered = root_counter("LINE")
        branch_missed, branch_covered = root_counter("BRANCH")

        def percentage(covered: int, missed: int) -> float:
            total = covered + missed
            return round(100.0 * covered / total, 4) if total else 100.0

        uncovered: list[dict[str, int]] = []
        for source_file in root.findall(".//sourcefile"):
            for line in source_file.findall("line"):
                item = {
                    "line": int(line.attrib["nr"]),
                    "missed_instructions": int(line.attrib.get("mi", "0")),
                    "covered_instructions": int(line.attrib.get("ci", "0")),
                    "missed_branches": int(line.attrib.get("mb", "0")),
                    "covered_branches": int(line.attrib.get("cb", "0")),
                }
                if item["missed_instructions"] > 0 or item["missed_branches"] > 0:
                    uncovered.append(item)

        # Put partially covered branch lines first, then wholly missed lines.
        uncovered.sort(
            key=lambda item: (
                0 if item["missed_branches"] and item["covered_branches"] else 1,
                -item["missed_branches"],
                item["line"],
            )
        )
        return {
            "line": {
                "covered": line_covered,
                "missed": line_missed,
                "total": line_covered + line_missed,
                "percent": percentage(line_covered, line_missed),
            },
            "branch": {
                "covered": branch_covered,
                "missed": branch_missed,
                "total": branch_covered + branch_missed,
                "percent": percentage(branch_covered, branch_missed),
            },
            "uncovered_or_partial_lines": uncovered[:180],
            "uncovered_line_count_reported": len(uncovered),
        }

    def _read_numbered_lines(self, path: Path, start_line: int, end_line: int) -> dict[str, Any]:
        if start_line < 1 or end_line < start_line:
            raise HarnessError("Line range must satisfy 1 <= start_line <= end_line.")
        if end_line - start_line + 1 > self.MAX_READ_LINES:
            raise HarnessError(f"A read call may request at most {self.MAX_READ_LINES} lines.")
        lines = path.read_text(encoding="utf-8").splitlines()
        actual_end = min(end_line, len(lines))
        selected = lines[start_line - 1 : actual_end]
        content = "\n".join(
            f"{line_number:4d}: {text}"
            for line_number, text in enumerate(selected, start=start_line)
        )
        return {
            "ok": True,
            "path": str(path),
            "start_line": start_line,
            "end_line": actual_end,
            "total_lines": len(lines),
            "content": content,
        }

    @staticmethod
    def _strip_markdown_fence(source: str) -> str:
        match = re.fullmatch(r"\s*```(?:java)?\s*\n(.*?)\n```\s*", source, flags=re.DOTALL)
        return match.group(1) if match else source

    @staticmethod
    def _sha256(path: Path) -> str:
        digest = hashlib.sha256()
        with path.open("rb") as stream:
            for block in iter(lambda: stream.read(1024 * 1024), b""):
                digest.update(block)
        return digest.hexdigest()

    @staticmethod
    def _truncate(text: str, limit: int) -> str:
        if len(text) <= limit:
            return text
        return text[:limit] + f"\n...[truncated {len(text) - limit} characters]"


def json_tool_result(result: dict[str, Any]) -> str:
    """Stable JSON serialization used in tool-response messages."""
    return json.dumps(result, ensure_ascii=False, sort_keys=True)

