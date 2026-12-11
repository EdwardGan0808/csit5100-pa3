# 覆盖率驱动的 Java 测试生成 Agent | Coverage-Driven Java Test Generation Agent

[中文](#zh-cn) · [English](#en)

<a id="zh-cn"></a>

## 中文

面向 CSIT5100 课程项目的自动化测试生成系统。使用 Python 编排大模型、JUnit 5 与 JaCoCo，将“生成测试—编译执行—分析覆盖率—反馈改进”连接为闭环，并通过写入范围限制、执行预算和失败回滚控制自动修改过程。

**技术栈：** Python、Java 17、JUnit 5、JaCoCo、OpenAI Responses 兼容接口。

### 实现重点

- **反馈驱动生成：** 根据未覆盖行及分支反馈，迭代完善针对 `ToolBox.java` 的测试。
- **受控工具接口：** 模型只能修改指定测试文件；通过源文件哈希检查保护被测实现。
- **失败回滚：** 编译或测试连续失败时恢复上一版通过的测试，保留失败记录。
- **执行约束：** 限制工具调用、测试数量和字节码指令规模，为 Java 子进程设置超时。
- **结果可追溯：** 保存基线、每轮覆盖率、模型与工具交互，以及最终测试代码。

### 已记录实验结果

| 指标 | 生成基线 | 第 5 轮结束 | 变化 |
|---|---:|---:|---:|
| 行覆盖率 | 96.9404%（1204/1242） | 98.5507%（1224/1242） | +1.6103 个百分点 |
| 分支覆盖率 | 90.8094%（1077/1186） | 96.5430%（1145/1186） | +5.7336 个百分点 |
| 测试数量 | 61 | 80 | +19 |
| 测试字节码指令数 | 3484 | 4062 | +578 |

数据来自 [coverage.csv](coverage_records/coverage.csv)。第 1–4 轮发生回滚，覆盖率保持基线；第 5 轮取得改进。这是一次已保存运行的结果，不代表对任意 Java 项目都能获得同等提升。覆盖率也不等于语义正确性。

### 复现条件

仓库包含 Agent 执行框架、最终测试和实验记录，**不包含完整的被测 Java 课程项目**。需要另行准备获授权的 `src/ToolBox.java`、JUnit console JAR、JaCoCo agent/CLI JAR，以及 JDK 17、Python 3.9+ 和课程模型服务访问权限。

```bash
python -m pip install -r requirements.txt
python main.py --project-root /path/to/26Assign1-task4 --iterations 5
```

在本地环境中配置 `COURSE_LLM_BASE_URL` 和 `COURSE_LLM_API_KEY`。原实验使用课程提供的 Responses 兼容接口，不能直接假设任意 Chat Completions 服务可替换。

`--reset-tests` 会覆盖目标测试文件，使用前请准备独立工作副本。完整目录与操作说明见 [原始复现指南](docs/REPRODUCING.md)，其中 `harness/` 路径适用于将本仓库放入该目录的情况。

### 代码与证据

| 文件 | 职责 |
|---|---|
| `main.py` | 命令行入口 |
| `agent_loop.py` | 模型交互、迭代控制与回滚 |
| `tool_interface.py` | Java 编译、测试、覆盖率与操作约束 |
| `Task4AgentTest.java` | 已保存的最终测试集 |
| `coverage_records/` | 基线及五轮完整记录 |

[课程报告](GanHounan_21347097_PA_3.pdf)保留原提交版本。本次文档更新未重新调用模型或运行 Java 全量实验。

---

<a id="en"></a>

## English

A CSIT5100 coursework project: a Python agent generates JUnit 5 tests, executes Java compilation and testing, reads JaCoCo feedback and iteratively improves coverage. The checked-in Java suite and coverage records document one completed run.

### Recorded results

| Measure | Generated baseline | Final iteration 5 |
|---|---:|---:|
| Line coverage | 96.9404% (1204/1242) | 98.5507% (1224/1242) |
| Branch coverage | 90.8094% (1077/1186) | 96.5430% (1145/1186) |
| Tests | 61 | 80 |
| Test bytecode instructions | 3484 | 4062 |

Source: [coverage.csv](coverage_records/coverage.csv). Iterations 1–4 rolled back and retained the baseline. Improvements occurred in iteration 5; failed iterations have not been removed. These are historical records, not newly reproduced results.

### How it works

1. Generate an initial test suite using the configured course model endpoint.
2. Compile and execute tests, then collect JaCoCo coverage.
3. Feed uncovered branches/lines back into the agent.
4. Accept passing updates or restore the previous suite after bounded failures.

The harness restricts writable Java output to `test/Task4AgentTest.java`, checks the protected source hash, limits test count and bytecode size, and bounds subprocess/tool attempts.

### Prerequisites and execution

This repository is a **harness and experiment artifact**, not the complete Java assignment. You must separately supply the authorised course project with `src/ToolBox.java`, JUnit console JAR and JaCoCo agent/CLI JARs. JDK 17, Python 3.9+ and course API access are required.

```bash
python -m pip install -r requirements.txt
python main.py --project-root /path/to/26Assign1-task4 --iterations 5
```

Set `COURSE_LLM_BASE_URL` and `COURSE_LLM_API_KEY` in your local environment. The recorded run used the course Responses-compatible endpoint; do not assume that substituting an arbitrary Chat Completions endpoint will work. The target Java project is where generated tests are written.

`--reset-tests` overwrites the target test file; use a separate working copy before enabling it. See the [detailed original reproduction guide](docs/REPRODUCING.md), whose `harness/` paths apply when this repository is copied into that directory.

### Files

- `main.py`: command-line entry point.
- `agent_loop.py`: model/tool orchestration and rollback.
- `tool_interface.py`: Java tools, coverage and safeguards.
- `Task4AgentTest.java`: final recorded generated suite.
- `coverage_records/`: preserved baseline and all five iterations.
- [Course report](GanHounan_21347097_PA_3.pdf): original submitted report, unchanged.

No API key is included. Coverage is specific to this target program and does not establish semantic correctness or general-purpose test-generation quality.
