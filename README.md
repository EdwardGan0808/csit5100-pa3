# Coverage-Driven Java Test Generation Agent

A CSIT5100 coursework project: a Python agent generates JUnit 5 tests, executes Java compilation and testing, reads JaCoCo feedback and iteratively improves coverage. The checked-in Java suite and coverage records document one completed run.

## Recorded results

| Measure | Generated baseline | Final iteration 5 |
|---|---:|---:|
| Line coverage | 96.9404% (1204/1242) | 98.5507% (1224/1242) |
| Branch coverage | 90.8094% (1077/1186) | 96.5430% (1145/1186) |
| Tests | 61 | 80 |
| Test bytecode instructions | 3484 | 4062 |

Source: [coverage.csv](coverage_records/coverage.csv). Iterations 1–4 rolled back and retained the baseline. Improvements occurred in iteration 5; failed iterations have not been removed. These are historical records, not newly reproduced results.

## How it works

1. Generate an initial test suite using the configured course model endpoint.
2. Compile and execute tests, then collect JaCoCo coverage.
3. Feed uncovered branches/lines back into the agent.
4. Accept passing updates or restore the previous suite after bounded failures.

The harness restricts writable Java output to `test/Task4AgentTest.java`, checks the protected source hash, limits test count and bytecode size, and bounds subprocess/tool attempts.

## Prerequisites and execution

This repository is a **harness and experiment artifact**, not the complete Java assignment. You must separately supply the authorised course project with `src/ToolBox.java`, JUnit console JAR and JaCoCo agent/CLI JARs. JDK 17, Python 3.9+ and course API access are required.

```bash
python -m pip install -r requirements.txt
python main.py --project-root /path/to/26Assign1-task4 --iterations 5
```

Set `COURSE_LLM_BASE_URL` and `COURSE_LLM_API_KEY` in your local environment. The recorded run used the course Responses-compatible endpoint; do not assume that substituting an arbitrary Chat Completions endpoint will work. The target Java project is where generated tests are written.

`--reset-tests` overwrites the target test file; use a separate working copy before enabling it. See the [detailed original reproduction guide](docs/REPRODUCING.md), whose `harness/` paths apply when this repository is copied into that directory.

## Files

- `main.py`: command-line entry point.
- `agent_loop.py`: model/tool orchestration and rollback.
- `tool_interface.py`: Java tools, coverage and safeguards.
- `Task4AgentTest.java`: final recorded generated suite.
- `coverage_records/`: preserved baseline and all five iterations.
- [Course report](GanHounan_21347097_PA_3.pdf): original submitted report, unchanged.

No API key is included. Coverage is specific to this target program and does not establish semantic correctness or general-purpose test-generation quality.
