# Decouple your agents — Java

Four challenges that take a plain Java agent loop from "a program that loses everything when it
crashes" to "a set of specialists, in two languages, that survive failures". No agent framework:
the loop is code you can read.

```
decouple-agents/
├── exercise/    <- you work here; the teaching moments are numbered TODOs
└── solution/    <- the same tree, finished
```

## The four challenges

| # | Challenge | The move |
|---|---|---|
| 1 | **A Java agent, made durable** | The agent loop runs in a Workflow and calls the model and its tools through Activity stubs. LLM calls and tool calls become Temporal Activities. |
| 2 | **Human in the loop** | The `bookTrip` tool parks the Workflow on `Workflow.await` until an `approve` Signal arrives, then books the trip as an Activity. |
| 3 | **Multi-agent** | A triage agent routes to two specialists — one over a Child Workflow, one over Nexus. Each is its own Workflow Execution on its own Task Queue. |
| 4 | **Heterogeneous agents** | The travel specialist is now **Python** (Strands Agents SDK) behind the same Nexus Operation. The Java orchestrator does not change. |

## Setup

Prerequisites: JDK 21+, Maven 3.9+, the [Temporal CLI](https://docs.temporal.io/cli), and for
challenge 4 Python 3.11+ with [uv](https://docs.astral.sh/uv/).

```bash
temporal server start-dev          # UI at http://localhost:8233
cd exercise                        # or cd solution
```

Model credentials arrive from the environment. Never hardcode a key.

```bash
export OPENAI_API_KEY=...          # injected by the lab
export OPENAI_BASE_URL=...         # optional; any OpenAI-compatible endpoint
export OPENAI_MODEL=gpt-6-luna     # optional, defaults to gpt-6-luna
```

All three are read by the Worker processes only. Workflow code never sees them: it cannot make
network calls, so it never talks to a model directly. It asks an Activity to.

## Running each challenge

Every challenge is a Worker in one terminal and a client in another. `./run` recompiles your edits
first, so what runs is always what is in the editor.

```bash
# Challenge 1
./run c1:worker
./run c1:client "What is the weather in Barcelona?"

# Challenge 2 — approve the agent's booking in the client terminal
./run c2:worker
./run c2:client "Book me a trip to Barcelona on 2026-09-15."
./run c2:client --approve c2-approval-xxxx     # release a run parked earlier

# Challenge 3 — the client registers the Nexus endpoint on first run
./run c3:worker
./run c3:client "What's the weather in Monaco, and what should I know about visiting?"

# Challenge 4 — three processes: Java Workers, Python Worker, client
./run c4:worker
(cd python-travel-planner && uv sync && uv run python worker.py)
./run c4:client "What should I know about visiting Monaco, and what is the weather there?"
```

## What to look for in the Temporal UI

- **Challenge 1** — one Workflow, and inside it one `CallModel` Activity per LLM turn plus one
  Activity per tool call. Kill the Worker mid-run and restart it: the conversation resumes from
  history and no completed step is paid for twice.
- **Challenge 2** — the Workflow sits *Running* between the agent's proposal and your approval, and
  no Worker holds it. After the `WorkflowExecutionSignaled` event comes the `BookTrip` Activity — the
  booking the human approved, running once — then one more model call for the final answer.
- **Challenge 3** — `StartChildWorkflowExecution` for the weather specialist,
  `NexusOperationScheduled` for the travel specialist, and two more Workflow Executions on the
  specialist Task Queue.
- **Challenge 4** — the orchestrator's history is unchanged from challenge 3, but the Workflow
  behind the Nexus Operation is a Python one. The one Activity in it is the entire Strands loop.

## Tools, frameworks and MCP

A tool is two things here: a `Tool` definition the model sees (name, description, parameters), and
a `case` in a `switch` that runs it. What the `case` calls decides how the tool runs: an Activity
stub runs it as an Activity, a Child Workflow stub as a Child Workflow, a Nexus service stub as a
Nexus Operation, and plain Workflow code - like challenge 2's approval wait - runs directly in the
Workflow.

Agent frameworks run this same loop for you. Temporal's
[Spring AI integration](https://github.com/temporalio/ai-integrations/tree/main/java/spring-ai)
does what this workshop does by hand: each model call and tool call becomes an Activity. An MCP
server is one more source of tools: give each one a definition and a `case` that calls the server
from an Activity, and its tools appear in history exactly like the weather tools do.

## Layout

```
solution/
├── pom.xml, run
├── python-travel-planner/                Python Nexus handler for challenge 4
└── src/main/java/io/temporal/workshop/
    ├── shared/
    │   ├── LlmActivities(+Impl).java     the model call, as an Activity (OpenAI Chat Completions over HTTP)
    │   ├── ChatMessage, ToolCall, Tool   the conversation and tool descriptions, as plain records
    │   ├── AgentLoop.java                challenge 1's loop, shared by challenges 2-4
    │   ├── WeatherActivities(+Impl).java four network calls, as Activities
    │   ├── WeatherTools.java             how the model sees the weather tools, and how a call runs
    │   ├── TravelActivities(+Impl).java  two network calls, as Activities
    │   ├── TravelTools.java              how the model sees the travel tools, and how a call runs
    │   ├── TemporalConnection.java       server address and Namespace
    │   └── NexusEndpoints.java           create a Nexus endpoint if it is missing
    ├── challenge1/                       WeatherAgentWorkflow, WorkerApp, ClientApp
    ├── challenge2/                       TripApprovalWorkflow, BookingActivities, WorkerApp, ClientApp
    ├── challenge3/                       TriageAgentWorkflow, SpecialistWorkflows, TravelPlannerService(+Impl), ...
    └── challenge4/                       TriageAgentWorkflow, WeatherSpecialistWorkflow, TravelPlannerService, ...
```

## References

- [OpenAI Chat Completions: function calling](https://platform.openai.com/docs/guides/function-calling)
- [Temporal Spring AI integration](https://github.com/temporalio/ai-integrations/tree/main/java/spring-ai)
- [Temporal Nexus (Java)](https://docs.temporal.io/develop/java/nexus)
