# Task 4 Coverage-Driven Agent Harness

This directory contains a controlled Python harness for generating JUnit 5 tests for
`ToolBox.java` with DeepSeek-V4.1-Flash through the course server's OpenAI Responses API.
It records a generated-suite baseline and at least five feedback-driven coverage iterations.

This README documents how to run the implementation. It is not the assignment report.
Write the report independently without LLM drafting or revision.

## 1. Required project layout

Copy `harness/` into a separate Stage 3 working copy of the Eclipse project. Copy the
provided `test/Task4AgentTest.java` into that project's `test/` folder.

The project must contain:

```text
26Assign1-task4/
├── src/ToolBox.java
├── test/Task4AgentTest.java
├── lib/junit-platform-console-standalone-1.10.0.jar
├── lib/jacocoagent.jar
├── lib/jacococli.jar
└── harness/
    ├── main.py
    ├── agent_loop.py
    ├── tool_interface.py
    ├── requirements.txt
    └── README.md
```

Do not modify `src/ToolBox.java`.

## 2. Prerequisites

- Python 3.9 or later.
- JDK 17, including `java`, `javac`, and `javap`.
- The individual course LLM API key issued by the teaching team.
- Campus network access, or the HKUST VPN when off campus.

In PowerShell, set JDK 17 and the two course API variables only for the current
terminal session:

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
$env:COURSE_LLM_BASE_URL="http://sccpu6.cse.ust.hk/v1"
$env:COURSE_LLM_API_KEY="YOUR_REAL_KEY"
```

Never place the API key in a project file, `.env`, README, log, screenshot, or submitted ZIP.

## 3. Install Python dependency

From the project root:

```powershell
python -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r harness\requirements.txt
```

The virtual environment is local setup only. Do not submit `.venv`.

## 4. Confirm Java tools and libraries

```powershell
& "$env:JAVA_HOME\bin\java.exe" -version
& "$env:JAVA_HOME\bin\javac.exe" -version
Test-Path lib\junit-platform-console-standalone-1.10.0.jar
Test-Path lib\jacocoagent.jar
Test-Path lib\jacococli.jar
```

All three `Test-Path` commands must print `True`.

## 5. First full experimental run

Run from the project root:

```powershell
python harness\main.py --project-root . --iterations 5 --reset-tests
```

The harness performs these stages automatically:

1. Resets `Task4AgentTest.java` to an empty skeleton.
2. Calls `deepseek-flash` to generate an initial suite.
3. Compiles and runs the suite.
4. Measures JaCoCo line and branch coverage and records the baseline.
5. Sends missed/partially covered line feedback to the backend.
6. Completes five improvement iterations.
7. Saves the final Java test file and all iteration records.

Do not manually copy model messages into Eclipse. The harness must conduct the loop.

## 6. Output records

Each run creates a timestamped folder such as:

```text
task4_records/run_20261106_203000/
├── run_manifest.json
├── coverage.csv
├── baseline.json
├── iteration_1.json
├── ...
├── iteration_5.json
├── baseline_jacoco.xml
├── iteration_1_jacoco.xml
├── ...
├── Task4AgentTest_baseline.java
├── Task4AgentTest_iteration_1.java
├── ...
└── Task4AgentTest_final.java
```

`coverage.csv` is the concise baseline/iteration coverage record. JSON files preserve
prompts, model responses, tool calls, compilation/test feedback, rollback status, and
coverage results. They do not contain the API key.

An iteration is complete only after compilation succeeds, every JUnit test passes, and
JaCoCo coverage is measured. If an improvement phase repeatedly fails, the harness restores
the previous passing suite, measures it, and records an unchanged rollback iteration rather
than hiding the unsuccessful attempt.

## 7. Built-in controls

- Only `test/Task4AgentTest.java` is writable through model tools.
- `ToolBox.java` is protected by a SHA-256 hash checked throughout the run.
- The backend does not receive arbitrary shell access.
- The suite is limited to 100 ordinary JUnit `@Test` methods.
- `javap -c` is used to enforce 20,000 generated-test bytecode instructions.
- Generated tests cannot start processes, mutate files, access networks, or call `ToolBoxRef`.
- Each phase has bounded API/tool calls and at most three failed coverage attempts.
- Java subprocesses have a timeout.
- Failed improvement phases roll back to the previous passing suite.

## 8. Troubleshooting

### `COURSE_LLM_API_KEY is not set`

Set `$env:COURSE_LLM_API_KEY` in the same PowerShell window used to run Python.

### `COURSE_LLM_BASE_URL is not set`

Set `$env:COURSE_LLM_BASE_URL="http://sccpu6.cse.ust.hk/v1"` in the same
PowerShell window used to run Python.

### `Cannot find javac`

Set `$env:JAVA_HOME` to the JDK 17 directory, not a JRE directory.

### HTTP/API error

Check the course API quota, key, and network connection. If you are off campus, connect to
the HKUST VPN first. Rerunning creates a new timestamped record folder; it does not overwrite
an earlier experiment. The harness allows up to 300 seconds per model request and visibly retries
transient timeouts, connection failures, and server-side 5xx errors up to five times in a phase;
these are transport controls and do not change the model's generation settings.

### Baseline fails

Open `baseline_failed.json`. It contains the model/tool transcript and compiler/test errors.
Fix harness implementation problems only; do not manually author the generated tests. Then
start a new full run.

### Coverage does not improve

That is a valid experimental outcome. Keep unchanged/decreased iteration records. Do not
delete or rewrite them merely to make the data look better.

## 9. Submission preparation

Submit the source harness, final `Task4AgentTest.java`, per-iteration records, README, and the
independently written report. Exclude:

- API keys and credential files
- `.venv/`
- `__pycache__/`
- `task4_build/`
- dependency/download caches
- temporary `latest_jacoco.*` files if phase-specific copies are already included

Before submission, run the final test suite once more and verify that it compiles, all tests
pass, and it remains within the test/instruction limits.

