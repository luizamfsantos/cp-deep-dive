# Chapter 15 — Backend: FastAPI

> **Phase 7: End-to-end application** · Estimated: ~5h · Status: ready-to-start · Last updated: 2026-04-19

## Goal

Implement the locked OpenAPI contract (Chapter 14) in **Python (FastAPI)**. Solve runs in a background worker; clients receive streaming incumbent updates via Server-Sent Events; cancellation is honored; an integration test proves the API returns valid schedules for the same input.

## Before you start

- **Prerequisites:** Chapter 14 (spec locked at `spec-nsp-app-v1.0`); Chapters 11–13 (v1/v2/v3 solvers).
- **Required reading:**
  - `specs/nsp-app/` (the whole thing — it's your source of truth).
  - `apps/shared/openapi.yaml` — you implement this, unchanged.
  - FastAPI docs: <https://fastapi.tiangolo.com/> — particularly background tasks and streaming responses.
- **Environment:**
  - Python: `uv` project at `apps/py-api/`; `fastapi[standard]`, `uvicorn`, `pydantic>=2.6`, `ortools`, `sse-starlette`.

## Concepts introduced this chapter

- **OpenAPI-first implementation** — the spec doc is the contract; servers implement, clients consume.
- **Pydantic v2** — typed payloads.
- **Background executor** — `asyncio.to_thread` (CP-SAT releases the GIL).
- **Server-Sent Events (SSE)** — one-way streaming from server to client; simpler than WebSockets for this use case.
- **Solver cancellation** — `solver.stop_search()` (from a callback) triggered by client disconnect.
- **Request lifecycle** — client connects → queues solve → worker picks up → streams incumbents → final event → connection closes.
- **Integration test** — solve a known instance through the API and assert hard-constraint satisfaction and the expected objective.
- **Generated client** — `openapi-typescript` produces TypeScript types from `openapi.yaml`; the web frontend consumes the API through the generated types.

## 1. Intuition

You have a spec; now you make it real. The point is to exercise the discipline of the contract: if the server returns something the spec doesn't allow, either the code or the spec is wrong. Running the same test cases in CI is your automatic spec-auditor.

From a user's perspective, hitting `POST /solve` on either backend must be identical: same request shape, same response events, same semantics. The runtime details (thread pool vs coroutine dispatcher) are hidden. Even the error envelopes must match — that's why `09-acceptance-criteria.md` pinned specific error codes.

The streaming contract matters. The solver produces an incumbent every few seconds; the UI shows "best obj: 152 (bound: 140, gap: 8%)" live. Clients that disconnect must cancel the solve — otherwise your server grinds on dead work.

## 2. Formal definition

### 2.1 Endpoints (copied from `06-api-contract.md`)

| Method | Path | Contract summary |
|---|---|---|
| POST | `/instances` | Body = Instance JSON. Returns `{id}`. |
| GET | `/instances/{id}` | Returns the stored instance + summary. |
| POST | `/solve` | Body = `{instanceId, timeLimitSeconds, weights?, hintScheduleId?}`. Returns `{runId}`. |
| GET | `/solve/{runId}` | Poll: current `{status, bestObj, bestBound, gap, elapsed}`. |
| GET | `/solve/{runId}/stream` | SSE stream; event types: `incumbent`, `bound_update`, `status_change`, `final`. |
| DELETE | `/solve/{runId}` | Cancel. Returns 204. |
| POST | `/schedules/{id}/validate` | Re-validate a manually-edited schedule. |
| POST | `/schedules/{id}/export` | Download as CSV/PDF. |

### 2.2 SSE event envelope

```json
{
  "event": "incumbent",
  "data": {
    "runId": "...",
    "objective": 152,
    "bound": 140,
    "gap": 0.079,
    "elapsedSeconds": 7.3,
    "scheduleId": "..."
  }
}
```

For `final`:

```json
{
  "event": "final",
  "data": {
    "runId": "...",
    "status": "OPTIMAL",
    "objective": 138,
    "bound": 138,
    "elapsedSeconds": 24.1,
    "scheduleId": "..."
  }
}
```

### 2.3 Runtime shape

```mermaid
sequenceDiagram
    autonumber
    participant UI
    participant API
    participant Solver
    UI->>API: POST /solve { instanceId }
    API-->>UI: 202 { runId }
    UI->>API: GET /solve/{runId}/stream (SSE)
    API->>Solver: start (background thread/coroutine)
    Solver-->>API: incumbent (obj=152)
    API-->>UI: event: incumbent
    Solver-->>API: bound_update (bound=140)
    API-->>UI: event: bound_update
    UI-->>API: (disconnect)
    API->>Solver: cancel
    Solver-->>API: stopped
```

## 3. Worked example by hand

Not applicable — you implement. But mentally rehearse this flow:

1. `POST /instances` with toy-01.json → 201, UUID.
2. `POST /solve` with `{instanceId, timeLimitSeconds: 10}` → 202, runId.
3. `GET /solve/{runId}/stream` → SSE: `incumbent obj=160 bound=140`, then `incumbent obj=152 bound=141`, ..., `final status=OPTIMAL obj=138`.
4. Verify: no background thread leaks after `final`. Verify: disconnect mid-stream triggers `cancelled` within 2s (per AC-5).

## 4. Python implementation

```
apps/py-api/
├── pyproject.toml
├── src/
│   └── nsp_api/
│       ├── __init__.py
│       ├── main.py            # FastAPI app
│       ├── models.py          # Pydantic v2 request/response
│       ├── storage.py         # in-memory store (swap later)
│       ├── solver_runner.py   # kicks off CP-SAT in a thread
│       └── sse.py             # SSE generator
└── tests/
    └── test_contract.py
```

```python
# apps/py-api/src/nsp_api/models.py
from typing import Literal
from pydantic import BaseModel, Field
from uuid import UUID


class SolveRequest(BaseModel):
    instance_id: UUID = Field(alias="instanceId")
    time_limit_seconds: float = Field(alias="timeLimitSeconds", ge=1, le=3600)
    weights: dict[str, int] | None = None
    hint_schedule_id: UUID | None = Field(default=None, alias="hintScheduleId")

    class Config:
        populate_by_name = True


class SolveResponse(BaseModel):
    run_id: UUID = Field(alias="runId")
    class Config: populate_by_name = True


class IncumbentEvent(BaseModel):
    event: Literal["incumbent"] = "incumbent"
    run_id: UUID
    objective: int
    bound: int | None
    gap: float | None
    elapsed_seconds: float


class FinalEvent(BaseModel):
    event: Literal["final"] = "final"
    run_id: UUID
    status: Literal["OPTIMAL", "FEASIBLE", "INFEASIBLE", "CANCELLED", "TIMEOUT"]
    objective: int | None
    bound: int | None
    elapsed_seconds: float
```

```python
# apps/py-api/src/nsp_api/solver_runner.py
import asyncio, threading, time, queue
from dataclasses import dataclass
from uuid import UUID, uuid4

from ortools.sat.python import cp_model

# reuse the chapter-11/12 models
from ch11_nsp_v1.src.model import build_model as build_hard
from ch12_nsp_v2.src.model_v2 import add_soft_objective, Weights


@dataclass
class RunHandle:
    run_id: UUID
    queue: asyncio.Queue    # events
    cancel_event: threading.Event
    started_at: float


class IncumbentCallback(cp_model.CpSolverSolutionCallback):
    def __init__(self, run_id, event_queue, cancel_event, loop):
        super().__init__()
        self._run_id = run_id
        self._q = event_queue
        self._cancel = cancel_event
        self._loop = loop
        self._start = time.monotonic()

    def on_solution_callback(self):
        if self._cancel.is_set():
            self.stop_search()
            return
        evt = {
            "event": "incumbent",
            "run_id": str(self._run_id),
            "objective": int(self.objective_value),
            "bound": int(self.best_objective_bound) if self.best_objective_bound is not None else None,
            "gap": ((self.objective_value - self.best_objective_bound) / max(abs(self.objective_value), 1)
                    if self.best_objective_bound is not None else None),
            "elapsed_seconds": time.monotonic() - self._start,
        }
        # thread → asyncio queue
        asyncio.run_coroutine_threadsafe(self._q.put(evt), self._loop)


def _solve_blocking(instance, weights, time_limit, handle: RunHandle, loop):
    model, x = build_hard(instance)
    add_soft_objective(model, x, instance, preferences={}, partners=[], weights=weights)
    solver = cp_model.CpSolver()
    solver.parameters.max_time_in_seconds = time_limit
    solver.parameters.num_search_workers = 8

    cb = IncumbentCallback(handle.run_id, handle.queue, handle.cancel_event, loop)
    status = solver.solve(model, cb)

    status_name = {
        cp_model.OPTIMAL: "OPTIMAL",
        cp_model.FEASIBLE: "FEASIBLE" if not handle.cancel_event.is_set() else "CANCELLED",
        cp_model.INFEASIBLE: "INFEASIBLE",
    }.get(status, "TIMEOUT")

    final = {
        "event": "final",
        "run_id": str(handle.run_id),
        "status": status_name,
        "objective": int(solver.objective_value) if status in (cp_model.OPTIMAL, cp_model.FEASIBLE) else None,
        "bound": int(solver.best_objective_bound) if status in (cp_model.OPTIMAL, cp_model.FEASIBLE) else None,
        "elapsed_seconds": solver.wall_time,
    }
    asyncio.run_coroutine_threadsafe(handle.queue.put(final), loop)
    asyncio.run_coroutine_threadsafe(handle.queue.put(None), loop)     # sentinel


async def start_run(instance, weights, time_limit) -> RunHandle:
    loop = asyncio.get_running_loop()
    handle = RunHandle(
        run_id=uuid4(),
        queue=asyncio.Queue(maxsize=1024),
        cancel_event=threading.Event(),
        started_at=time.monotonic(),
    )
    loop.run_in_executor(
        None,
        _solve_blocking, instance, weights, time_limit, handle, loop,
    )
    return handle
```

```python
# apps/py-api/src/nsp_api/main.py
import asyncio, json
from uuid import UUID
from fastapi import FastAPI, HTTPException, Request
from sse_starlette.sse import EventSourceResponse

from .models import SolveRequest, SolveResponse
from .storage import store
from .solver_runner import start_run

app = FastAPI(title="NSP App (Python)", version="1.0.0")
_runs: dict[UUID, "RunHandle"] = {}


@app.post("/instances", status_code=201)
async def post_instance(inst: dict):
    iid = store.put_instance(inst)
    return {"id": str(iid)}


@app.get("/instances/{id}")
async def get_instance(id: UUID):
    return store.get_instance(id) or HTTPException(404)


@app.post("/solve", response_model=SolveResponse, status_code=202)
async def post_solve(req: SolveRequest):
    instance = store.get_instance(req.instance_id)
    if instance is None:
        raise HTTPException(404, "Instance not found")
    handle = await start_run(instance, req.weights, req.time_limit_seconds)
    _runs[handle.run_id] = handle
    return {"runId": str(handle.run_id)}


@app.get("/solve/{run_id}/stream")
async def stream(run_id: UUID, request: Request):
    handle = _runs.get(run_id)
    if handle is None:
        raise HTTPException(404)

    async def event_gen():
        try:
            while True:
                if await request.is_disconnected():
                    handle.cancel_event.set()
                    break
                try:
                    evt = await asyncio.wait_for(handle.queue.get(), timeout=1.0)
                except asyncio.TimeoutError:
                    yield {"event": "heartbeat", "data": "{}"}
                    continue
                if evt is None:
                    break
                yield {"event": evt["event"], "data": json.dumps(evt)}
        except asyncio.CancelledError:
            handle.cancel_event.set()
            raise

    return EventSourceResponse(event_gen())


@app.delete("/solve/{run_id}", status_code=204)
async def cancel(run_id: UUID):
    handle = _runs.get(run_id)
    if handle is None:
        raise HTTPException(404)
    handle.cancel_event.set()
    return None
```

## 6. MiniZinc implementation

Not applicable — the backends wrap CP-SAT directly.

## 7. Comparison & takeaways

| Axis | FastAPI (Python) |
| --- | --- |
| Routing DSL | Decorators (`@app.get`) |
| Request deserialization | Pydantic v2 (rich validation) |
| Background solve | `run_in_executor` (thread pool) |
| Cancellation propagation | `threading.Event` checked in callback |
| SSE | `sse-starlette` (third-party but mature) |
| OpenAPI generation | FastAPI auto-generates (at `/openapi.json`) |
| Hot reload | `uvicorn --reload` |
| Typical LOC for the service | ~250 |

**Key insight:** Clients only see the wire contract; the server's internal idioms (thread pool, queues) are invisible to them. This is the payoff of the spec-driven approach: runtime choice is a tactical decision inside each server, not a contract choice.

## 8. Exercises

**Exercise 15-A: Top-k solutions.** Add an endpoint `POST /solve/topk` that returns the `k` best distinct feasible schedules (not just the optimum). Use `model.add` to forbid each returned solution, then re-solve. Stream them as one SSE per solution.

<details><summary>Hint</summary>
After finding a solution, add the constraint `sum((x[n,d,s] for each on-cell)) <= total_on_cells - 1` to exclude it, then re-solve. Stop at `k` or when `INFEASIBLE`.
</details>

**Exercise 15-B: API-key auth.** Add `Authorization: Bearer <key>` middleware. Reject missing/invalid keys with 401. Keys hard-coded in env var for v1; move to a DB later.

<details><summary>Hint</summary>
Use a `Depends(require_api_key)` dependency.
</details>

**Exercise 15-C: Rate limiting.** Cap each API key to 10 solve runs per minute. Return 429 with `Retry-After` header on overage.

<details><summary>Hint</summary>
`slowapi` middleware.
</details>


**Exercise 15-D: Generate the TypeScript client.** Run `openapi-typescript apps/shared/openapi.yaml -o apps/web/src/api/types.ts`. Write a tiny `apiClient.ts` that wraps the API behind a typed interface. Ship this as the foundation for Chapter 16.

<details><summary>Hint</summary>
```typescript
// apps/web/src/api/apiClient.ts
import type { paths } from "./types";
export function makeClient(baseUrl: string) {
  return {
    postInstance: (body: paths["/instances"]["post"]["requestBody"]["content"]["application/json"]) =>
      fetch(`${baseUrl}/instances`, { method: "POST", body: JSON.stringify(body) })
        .then(r => r.json()),
    // ... and so on for each endpoint
  };
}
```
</details>

## 9. Self-check

<details><summary>Q1: How do you cancel a running solve cleanly in each runtime?</summary>
Python: a `threading.Event` set by the HTTP layer; the `CpSolverSolutionCallback.on_solution_callback` checks it and calls `self.stop_search()`.
</details>

<details><summary>Q2: Right status code for "still thinking, partial solution available"?</summary>
202 Accepted for the initial `POST /solve` (we've started, not done). The SSE stream carries the partial solutions; the final event carries a terminal status ("OPTIMAL", "FEASIBLE", "CANCELLED", "TIMEOUT"). Don't use a non-standard 2xx code for partial — use events.
</details>

<details><summary>Q3: Why SSE and not WebSockets?</summary>
SSE is one-way (server → client), which is all we need for solve streaming. Simpler to proxy, plays nice with HTTP/2, gracefully reconnects. WebSockets are for bidirectional chat-like flows — overkill here.
</details>

<details><summary>Q4: What happens if the client loses connection mid-solve?</summary>
The server detects the disconnect (FastAPI: `request.is_disconnected()`). It sets the cancel event; the solver checks the flag at its next callback and stops. The run's state transitions to `cancelled` in the store. Any future `GET /solve/{runId}` reports `cancelled`.
</details>

<details><summary>Q5: Why keep a hand-maintained OpenAPI document rather than only generating it from code?</summary>
One source of truth. If the contract is regenerated from code, it can drift silently. A hand-maintained `openapi.yaml` forces you to update the contract deliberately. FastAPI can generate its own from code for development, but the authoritative doc is the file in `apps/shared/`.
</details>

## 10. What this unlocks

With the backend live on the contract, you can build the **UI** against it in **Chapter 16** — Vite + React 19 + React Router v7.

## 11. Further reading

- FastAPI docs: <https://fastapi.tiangolo.com/> — especially [background tasks](https://fastapi.tiangolo.com/tutorial/background-tasks/) and [streaming responses](https://fastapi.tiangolo.com/advanced/custom-response/#streamingresponse).
- `sse-starlette` for SSE: <https://github.com/sysid/sse-starlette>
- Pydantic v2 migration guide: <https://docs.pydantic.dev/latest/migration/>.
- MDN on Server-Sent Events: <https://developer.mozilla.org/en-US/docs/Web/API/Server-sent_events>.
- `openapi-typescript`: <https://github.com/openapi-ts/openapi-typescript>.
