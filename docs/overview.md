# cp-deep-dive — Overview

**Purpose:** become a practitioner of Constraint Programming / Constraint Optimization, using the Nurse Scheduling Problem as the running use case, with Google OR-Tools CP-SAT via **Python**, plus **MiniZinc** as a teaching companion.

This file is a short summary of the project. The entry point for the repo is [`../README.md`](../README.md). For the living plan see [`plan.md`](plan.md). For deep knowledge see [`knowledge/`](knowledge/).

## The field in one paragraph

*Constraint Programming (CP)* is a way to describe a problem as **variables + constraints + an objective**, and let a solver search for assignments that satisfy the constraints (and optimize the objective, if any). You do not tell the solver *how* to search — you tell it *what* must be true. Modern CP solvers like Google's CP-SAT combine tree search with SAT-style clause learning and specialized propagators for global constraints (`AllDifferent`, `Cumulative`, `Circuit`, …). They're the right tool for discrete combinatorial problems — scheduling, routing, assignment, packing — where the search space is astronomically large but heavily structured.

## The tools we'll use

| Tool | Role | When |
|---|---|---|
| **OR-Tools CP-SAT** (Google, v9.15+) | Primary solver. Hybrid CP + SAT + LP, handles large integer problems. Python first-party. | Every example. |
| **Python (uv + 3.12+)** | First-party CP-SAT bindings + the app's Python backend (FastAPI). | Every chapter; `apps/py-*`. |
| **MiniZinc (v2.8+)** | Solver-agnostic declarative modeling. Teaching tool for Phase 3; used during NSP prototyping. | When the declarative form clarifies the math. |
| **Vite + React 19 + React Router v7 (framework mode) + Tailwind 4 + shadcn/ui** | Frontend for NSP app. Fast, modern, lightweight. | Phase 7 (app). |

## The problem we'll solve (the running example)

The **Nurse Scheduling Problem (NSP)** — assign nurses to shifts across a planning horizon subject to hard rules (coverage, labor law, skill mix) and soft rules (preferences, fairness, workload balance). It's the canonical real-world CP scheduling problem: well-studied, has standard benchmark datasets (NSPLib, INRC-I, INRC-II), and maps cleanly to CP-SAT's `Interval` + `Cumulative` + Boolean machinery. We'll build it progressively, from toy instances up to a full application with a web UI.

## Learning ladder (7 phases, 16 chapters)

1. **Phase 1 — CP theory** (ch. 1) — what it is, why it beats MILP/heuristics for some problems, core vocabulary.
2. **Phase 2 — CP-SAT basics** (ch. 2, 4–6) — hello world, puzzles (N-Queens/cryptarithmetic), optimization, global-constraints tour.
3. **Phase 3 — MiniZinc** (ch. 7–8) — declarative modeling tour, then prototype-then-port pattern.
4. **Phase 4 — Scheduling primitives** (ch. 9–10) — `IntervalVar`, `Cumulative`, `NoOverlap`, job-shop; calendar time, shifts, transitions.
5. **Phase 5 — Nurse Scheduling I/II/III** (ch. 11–13) — toy NSP → soft constraints/fairness → INRC-II benchmark-scale + tuning.
6. **Phase 6 — Spec-driven app design** (ch. 14) — write and lock `specs/nsp-app/` before any app code.
7. **Phase 7 — End-to-end application** (ch. 15–17) — FastAPI backend, Vite+RR7 frontend, containerized, deployed.

Detailed plan with chapter-by-chapter breakdown: [`plan.md`](plan.md).

## Knowledge base

Deep-dive notes already in the repo:

- [`knowledge/cp-theory/overview.md`](knowledge/cp-theory/overview.md) — ELI5 CP primer, CSP vs COP, how solvers work (propagation + search + LCG), global constraints, CP vs MILP vs SAT comparison, 12-source bibliography.
- [`knowledge/cp-sat/overview.md`](knowledge/cp-sat/overview.md) — OR-Tools CP-SAT reference: install, core API, constraints table, scheduling primitives, search tuning, best practices.
- [`knowledge/minizinc/overview.md`](knowledge/minizinc/overview.md) — MiniZinc language tour, FlatZinc architecture, backends, how it fits with CP-SAT.
- [`knowledge/nurse-scheduling/overview.md`](knowledge/nurse-scheduling/overview.md) — NSP deep dive: NP-hardness, hard/soft constraint taxonomy, benchmarks (NSPLib, INRC-I/II), CP-SAT modeling sketches, seminal papers.
- [`knowledge/ecosystem/overview.md`](knowledge/ecosystem/overview.md) — Choco, Gecode, Chuffed, Timefold, Z3, MILP solvers, modeling layers, 2024–2026 trends, picking-a-tool mental model.

## Current status

**Phase 0.5 — Full scaffold: ✅ Complete.** Kotlin was removed per [ADR 0005](adr/0005-drop-kotlin.md): chapters 3 and 18 no longer exist, and the remaining chapter numbers are unchanged. What remains:

- `apps/py-cp-sat/` (uv workspace, ch02 runs, ch04–ch13 stubs) + `apps/py-api/` (FastAPI).
- `apps/web/` (Vite 8 + React 19 + RR7 framework mode + Tailwind 4 + shadcn/ui + TanStack Query 5) — build/test/lint all green.
- `apps/shared/openapi.yaml` + JSON schemas (validated against 2020-12).
- `specs/nsp-app/` 10-file skeleton (unlocked; filled in Chapter 14).
- All 16 chapter MDs under `docs/chapters/` — teaching-ladder structure (intuition → formal → Python → MiniZinc → exercises).
- 6 ADRs (`docs/adr/`), GitHub Actions CI, `data/nsp/` (toy-01, toy-02), `benchmarks/` folder.

**Phase 1 is open.** Start at [`chapters/01-what-is-cp.md`](chapters/01-what-is-cp.md).

## Key external references

- Wikipedia — [Constraint programming](https://en.wikipedia.org/wiki/Constraint_programming)
- Google OR-Tools — [docs home](https://developers.google.com/optimization), [intro](https://developers.google.com/optimization/introduction), [CP section](https://developers.google.com/optimization/cp), [CP-SAT solver](https://developers.google.com/optimization/cp/cp_solver), [scheduling](https://developers.google.com/optimization/scheduling), [employee scheduling](https://developers.google.com/optimization/scheduling/employee_scheduling)
- MiniZinc — [minizinc.org](https://www.minizinc.org/)

Full annotated reference lists live inside each `docs/knowledge/<area>/overview.md`.
