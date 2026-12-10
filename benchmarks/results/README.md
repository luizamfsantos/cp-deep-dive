# benchmarks/results/

One subdirectory per benchmark run, named by run-id (e.g. `2026-04-baseline`
or ISO-ish timestamp like `2026-04-19T211500`).

## Layout

Inside each run directory:

```
results.csv                     <- all runs, one row per (solver, instance)
<instance-id>-<solver>.json     <- one per run, with the incumbent trajectory
```

## CSV schema

`results.csv` is UTF-8, comma-separated, with the following columns:

| Column          | Type   | Description                                               |
|-----------------|--------|-----------------------------------------------------------|
| `timestamp`     | string | ISO-8601 UTC of when this solver run started.             |
| `instance_id`   | string | The `id` field from the NSP instance JSON.                |
| `solver`        | string | `cpsat`, `timefold`, `choco`.                             |
| `status`        | string | `optimal`, `feasible`, `infeasible`, `unknown`, `error`.  |
| `objective`     | number | Soft-penalty objective (lower is better). Empty if none.  |
| `bound`         | number | Best dual bound; only CP-SAT reports it today.            |
| `gap`           | number | `(objective - bound) / |objective|` clamped to `[0, 1]`.  |
| `solve_seconds` | number | Solver-reported wall time (what the solver saw).          |
| `wall_seconds`  | number | Runner-measured wall time including subprocess spawn.     |

`wall_seconds - solve_seconds` captures the one-off cost of forking a JVM
or a Python interpreter. On toy instances that gap is often the majority
of the total — don't mistake it for solve cost.

## Per-run JSON schema

Each `<instance>-<solver>.json` mirrors the CSV row plus an incumbent
trajectory:

```json
{
  "timestamp": "2026-04-19T21:15:00Z",
  "instanceId": "toy-01",
  "solver": "cpsat",
  "status": "optimal",
  "objective": 0.0,
  "bound": 0.0,
  "gap": 0.0,
  "solveSeconds": 0.12,
  "wallSeconds": 1.83,
  "trajectory": [
    {"tSeconds": 0.12, "objective": 0.0}
  ]
}
```

The current adapter set records only the final incumbent because neither
Choco's minimal CLI nor the Timefold CLI stream intermediate scores yet.
The CP-SAT adapter has the plumbing to emit a full trajectory — the bench
wrapper just needs a progress callback wired in.

## Reproducing

The runner that produced `2026-04-baseline/` was Kotlin and has been removed
([ADR 0005](../../docs/adr/0005-drop-kotlin.md)). To reproduce those numbers,
check out the `kotlin-archive` tag and run `./benchmarks/run-baseline.sh` there.
A Python replacement is future work.

## Solver notes (historical baseline)

- **cpsat** — `nsp_core.solve(objective="weighted")` via a thin Python wrapper.
- **timefold** — the Timefold port (removed); objective = `-softScore`.
- **choco** — the Choco port (removed); objective = the model's minimised total.

The three solvers' objectives are comparable in direction (smaller is better)
but not in absolute units: CP-SAT's weighted sum embeds the full
`ObjectiveWeights`, while Timefold and Choco used flat `1`-per-unit weights.
