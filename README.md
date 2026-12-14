# CPU Process Scheduler Simulator

A modular, discrete-event single-CPU scheduler simulator implemented in pure Java (Java 17+ standard library only). It runs the same workload across six classic CPU scheduling policies and reports Gantt charts, per-process metrics, and aggregate performance comparisons.

## Algorithms Implemented

1. **FCFS (`FCFSScheduler`)** — Non-preemptive, FIFO `ArrayDeque` ready queue.
2. **SJF (`SJFScheduler`)** — Non-preemptive, `PriorityQueue` ordered by burst time, then arrival time, then input order.
3. **SRT (`SRTScheduler`)** — Preemptive SJF, `PriorityQueue` ordered by remaining time; preempts only when a ready process has strictly smaller remaining time.
4. **Round Robin (`RoundRobinScheduler`)** — Preemptive time-sliced scheduling with a FIFO `ArrayDeque` and configurable quantum (default `4`).
5. **Priority Non-Preemptive (`PriorityNonPreemptiveScheduler`)** — `PriorityQueue` ordered by priority (lower integer = higher priority), then arrival time, then input order.
6. **Priority Preemptive (`PriorityPreemptiveScheduler`)** — `PriorityQueue` ordered by priority; preempts only when a ready process has strictly higher priority (smaller integer).

## Build & Run Commands

Compile all source files into the `out/` directory:

**Windows (PowerShell / Command Prompt):**
```powershell
javac -d out -sourcepath src src\Main.java src\VerificationTest.java src\ui\SchedulerGUI.java
```

**macOS / Linux:**
```bash
javac -d out -sourcepath src src/Main.java src/VerificationTest.java src/ui/SchedulerGUI.java
```

Launch the Swing GUI (branch `ui`):
```bash
java -cp out ui.SchedulerGUI
```

Run the automated verification suite (checks all expected sample values, scenarios, edge cases, and input validation):
```bash
java -cp out VerificationTest
```

Run the CLI simulator on a workload file:
```bash
# Run with no arguments (defaults to tests/01_sample.txt, q = 4 — works directly from IDE Run)
java -cp out Main

# Run all 6 algorithms on a specific workload with default quantum (q = 4)
java -cp out Main tests/01_sample.txt

# Run all 6 algorithms with custom Round Robin quantum (e.g. q = 2)
java -cp out Main tests/01_sample.txt 2
```

Run all five test scenarios:
```bash
java -cp out Main tests/01_sample.txt
java -cp out Main tests/02_same_arrival.txt
java -cp out Main tests/03_convoy_effect.txt
java -cp out Main tests/04_arrival_gaps.txt
java -cp out Main tests/05_starvation.txt
```

## Project Structure

- `src/model/PCB.java` — Process Control Block storing static attributes (`pid`, `arrivalTime`, `burstTime`, `priority`, `inputOrder`) and dynamic metrics (`remainingTime`, `startTime`, `finishTime`, `waitingTime`, `turnaroundTime`, `responseTime`), plus a copy constructor and state reset helper.
- `src/model/GanttSegment.java` — Represents a contiguous `[startTime-endTime label]` execution or `IDLE` interval.
- `src/model/SchedulerConfig.java` — Holds scheduler configuration (Round Robin `timeQuantum`, default `4`).
- `src/model/SimulationResult.java` — Immutable result object holding the algorithm name, completed PCBs, Gantt segments, averages, CPU utilization, throughput, and context switches.
- `src/scheduler/Scheduler.java` — Common interface implemented by all six scheduling algorithms (`schedule(...)` and `getName()`).
- `src/scheduler/SchedulerUtils.java` — Shared helpers for deep-copying PCBs, sorting and enqueueing arrivals, executing one clock tick, merging Gantt ticks, counting context switches, and calculating all final metrics.
- `src/scheduler/FCFSScheduler.java` — First-Come, First-Served scheduler (`ArrayDeque`).
- `src/scheduler/SJFScheduler.java` — Non-preemptive Shortest Job First scheduler (`PriorityQueue`).
- `src/scheduler/SRTScheduler.java` — Preemptive Shortest Remaining Time scheduler (`PriorityQueue`).
- `src/scheduler/RoundRobinScheduler.java` — Preemptive Round Robin scheduler (`ArrayDeque`) enforcing arrival-before-requeue ordering at each tick.
- `src/scheduler/PriorityNonPreemptiveScheduler.java` — Non-preemptive Priority scheduler (`PriorityQueue`).
- `src/scheduler/PriorityPreemptiveScheduler.java` — Preemptive Priority scheduler (`PriorityQueue`).
- `src/io/ProcessFileParser.java` — Parses whitespace-separated workload files, ignores `#` comments and blank lines, and validates columns, types, bounds, and duplicate PIDs.
- `src/io/ReportPrinter.java` — Prints formatted Gantt charts, aligned per-process tables, summary metrics, and multi-algorithm comparisons.
- `src/Main.java` — CLI entry point for running workloads from the terminal.
- `src/VerificationTest.java` — Standalone test runner verifying correctness without external libraries.
- `tests/01_sample.txt` .. `tests/05_starvation.txt` — Five test workloads covering baseline correctness, simultaneous arrivals, convoy effect, CPU idle gaps, and starvation.
