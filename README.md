# cp-deep-dive

*A practical, top-to-bottom deep dive into Constraint Programming with
OR-Tools CP-SAT in Python, culminating in a full
end-to-end Nurse Scheduling Problem (NSP) application.*

> Why does this repo exist? Read the companion essay:
> **[The field that schedules your world](https://vanja.io/the-field-that-schedules-your-world/)**
> — a plain-English tour of Constraint Programming and why the Nurse Scheduling
> Problem is the perfect way to learn it.

[![CI](https://github.com/vpetreski/cp-deep-dive/actions/workflows/ci.yml/badge.svg)](https://github.com/vpetreski/cp-deep-dive/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![Python](https://img.shields.io/badge/python-3.12%2B-informational)](https://www.python.org/)

---

## Estimated time to mastery

| What | Hours |
|---|---|
| Reading + coding the 16 chapters (one concept → Python → MiniZinc) | **~57 h** |
| Working through end-of-chapter exercises | **+20–30 h** |
| Reading the linked papers and the OR-Tools / MiniZinc docs | **+5–10 h** |
| **Total — cold start to "I can model and solve a real production problem"** | **~90–110 h** |

Most people finish the 16-chapter spine in **2–3 weeks full-time**, or
**about 3 months** at 8–10 hours a week. Time compresses significantly if you
know Python or have prior OR / SAT experience.

See [`docs/plan.md`](docs/plan.md) for per-chapter hour targets and
[`PROGRESS.md`](PROGRESS.md) for a personal tracker you can fork.

---

## Table of contents

- [What you'll learn](#what-youll-learn)
- [Who this is for](#who-this-is-for)
- [The 16-chapter ladder](#the-16-chapter-ladder)
- [What you'll build](#what-youll-build)
- [Quick start](#quick-start)
- [How to learn with this repo](#how-to-learn-with-this-repo)
- [Track your progress](#track-your-progress)
- [Repo layout](#repo-layout)
- [Tech stack](#tech-stack)
- [Status](#status)
- [Contributing, licence, citation](#contributing-licence-citation)

---

## What you'll learn

- The vocabulary of Constraint Programming: variables, domains, propagation,
  search, global constraints, symmetry breaking, linear relaxations.
- How **OR-Tools CP-SAT** — Google's hybrid CP + SAT + LP solver — actually
  works, and how to coax it into solving your problem *fast*.
- How to model in **Python** with the first-party bindings.
- How to use **MiniZinc** as a declarative companion — write the model
  solver-agnostically, then port it to CP-SAT by hand.
- How to build a full **Nurse Scheduling Problem** solver and ship it behind
  a FastAPI backend with a Vite + React web UI.

## Who this is for

- **Software engineers** who have a real scheduling / allocation / routing
  problem and want to learn CP well enough to model it.
- **Data scientists and ML engineers** exploring combinatorial decision-making
  beyond gradient-based optimisation.
- **CS students** who've seen SAT / ILP in class and want to see CP at
  production scale.

You don't need prior CP experience. You do need comfort with one modern
programming language (Python), basic git, and a willingness to read
runnable code.

## The 16-chapter ladder

Chapters 3 and 18 were Kotlin-only and were removed ([ADR 0005](docs/adr/0005-drop-kotlin.md)); the other chapters keep their numbers.

```
Phase 1  Intuition + vocabulary           ch. 1–2     first working solve
Phase 2  Core modelling                   ch. 4–6     puzzles, optimization, global constraints
Phase 3  Bridges                          ch. 7–8     MiniZinc → CP-SAT
Phase 4  Scheduling primitives            ch. 9–10    job-shop + shifts
Phase 5  Nurse Scheduling I / II / III    ch. 11–13   hard → soft → benchmarks
Phase 6  Spec-driven app design           ch. 14      lock the NSP app spec
Phase 7  End-to-end NSP application       ch. 15–17   backends, frontend, deploy
```

Full breakdown with hours and concrete deliverables per chapter:
[`docs/plan.md`](docs/plan.md).

## What you'll build

Working by the end of the curriculum:

1. **`nsp-core`** — a shared NSP solver library in Python
   (`apps/py-cp-sat/nsp-core/`).
2. **`py-api`** — a FastAPI + SQLModel + SSE backend implementing the
   [OpenAPI 3.1 contract](apps/shared/openapi.yaml).
3. **`web`** — a Vite + React 19 + React Router v7 frontend: instance upload,
   live solve view (SSE-streamed incumbents), schedule / coverage / Gantt
   views, infeasibility explorer, dark mode.

## Quick start

```bash
# 1. Clone
git clone https://github.com/vpetreski/cp-deep-dive.git
cd cp-deep-dive

# 2. Read the overview + the plan (30 min)
$EDITOR docs/overview.md docs/plan.md

# 3. Open Chapter 1 and follow from there
$EDITOR docs/chapters/01-what-is-cp.md
```

Per-language prerequisites (install only when you reach the phase that needs
them — each chapter README tells you):

- **Python chapters (Phase 2+):** Python 3.12+, [uv](https://github.com/astral-sh/uv).
  Then in the chapter directory: `uv sync --all-packages && uv run pytest`.
- **MiniZinc chapters (Phase 3):** [MiniZinc 2.8+](https://www.minizinc.org/software.html).
- **App build (Phase 7):** Node 22 LTS, Docker (for containerisation demo).

To run the finished end-to-end app today:

```bash
# Python backend
cd apps/py-api && uv sync && uv run uvicorn py_api.main:app --reload

# Web UI (in another shell)
cd apps/web && npm ci && npm run dev
```

Open `http://localhost:5173`, upload `data/nsp/toy-01.json`, and watch it solve.

## How to learn with this repo

Linear, one chapter at a time:

1. Read `docs/chapters/NN-*.md` — intuition → formal → worked example.
2. Run the **Python** code: `cd apps/py-cp-sat/chNN-* && uv run python -m <pkg>`.
3. Skim the MiniZinc model if the chapter has one in `apps/mzn/`.
4. Do the 3–5 exercises at the end of the chapter; hidden answers live in
   `solutions/` next to the exercise.
5. Tick the chapter off in your fork's `PROGRESS.md`, commit, move on.

## Track your progress

[`PROGRESS.md`](PROGRESS.md) is a personal, markdown-only tracker. Fork the
repo, open that file in your copy, and tick items off as you go. It has
per-chapter checkboxes, space for estimated vs actual hours, a log for
exercise answers, and prompts for end-of-phase reflection.

Because it's ordinary markdown, you can:

- edit it in your editor or on GitHub directly;
- commit it on your own branch (`learn/<you>`) to have a history of your
  progress;

## Repo layout

```
cp-deep-dive/
├── README.md                    ← you are here
├── PROGRESS.md                  ← personal learner tracker (fork & fill)
├── CONTRIBUTING.md CODE_OF_CONDUCT.md SECURITY.md CHANGELOG.md CITATION.cff
├── LICENSE (Apache-2.0) NOTICE
├── docs/
│   ├── overview.md              ← the field in one page
│   ├── plan.md                  ← 16-chapter roadmap, hours, deliverables
│   ├── chapters/                ← per-chapter teaching notes
│   ├── knowledge/               ← reference encyclopedia
│   │   ├── cp-theory/ cp-sat/ minizinc/
│   │   ├── nurse-scheduling/ ecosystem/
│   └── adr/                     ← architecture decision records
├── specs/nsp-app/               ← locked v2.0 NSP app spec (11 files)
├── apps/
│   ├── py-cp-sat/               ← Python chapter code (ch02, ch04–ch13 + nsp-core)
│   ├── mzn/                     ← MiniZinc teaching models
│   ├── py-api/                  ← FastAPI NSP backend (Phase 7)
│   ├── web/                     ← Vite + React 19 + RR7 NSP frontend
│   └── shared/                  ← OpenAPI 3.1 + JSON Schemas
├── benchmarks/                  ← historical baseline results
├── data/nsp/                    ← NSP instances (toy + NSPLib + INRC pointers)
├── tools/                       ← standalone utilities (schedule validator)
└── .github/workflows/           ← CI (Python, Web jobs)
```

## Tech stack

| Layer | Choice |
|---|---|
| Python | 3.12+ via [uv](https://github.com/astral-sh/uv) |
| Node | 22 LTS |
| Primary solver | OR-Tools CP-SAT 9.15+ |
| Modelling companion | MiniZinc 2.8+ |
| Backend | FastAPI + SQLModel + sse-starlette + Pydantic v2 |
| Frontend | Vite + React 19 + React Router v7 + TypeScript 5 + Tailwind + shadcn/ui + TanStack Query |
| Testing | pytest + Hypothesis (Py), Vitest + Playwright (Web) |
| Lint | ruff + mypy --strict (Py), eslint + `tsc --noEmit` (Web) |
| Containers | Docker, Docker Compose |
| CI | GitHub Actions |

## Status

**v0.1.0 — the curriculum is complete and runnable end-to-end.**

- ✅ 16 chapters written (`docs/chapters/`; 3 and 18 removed with Kotlin)
- ✅ Python nsp-core library
- ✅ FastAPI backend and web UI (instance upload, live solve, schedule / coverage / Gantt / infeasibility views)
- ✅ NSP spec v2.0 locked (`specs/nsp-app/`)
- ✅ GitHub Actions CI (Python, Web)
- ❌ Kotlin (`cpsat-kt`, `kt-*`, Timefold/Choco ports): removed, see [ADR 0005](docs/adr/0005-drop-kotlin.md). The last commit that has it is tagged `kotlin-archive`.

See [`CHANGELOG.md`](CHANGELOG.md) for the full release notes.

## Contributing, licence, citation

- **Contributing:** see [`CONTRIBUTING.md`](CONTRIBUTING.md). Typo fixes and
  clearer explanations are especially welcome; bigger changes should start as
  an issue. 
- **Code of Conduct:** [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) (Contributor
  Covenant 2.1).
- **Security:** private report flow in [`SECURITY.md`](SECURITY.md).
- **Licence:** [Apache-2.0](LICENSE) — same as OR-Tools, with third-party
  attributions in [`NOTICE`](NOTICE).
- **Citation:** [`CITATION.cff`](CITATION.cff) — the "Cite this repository"
  button on GitHub uses it.

If this curriculum helped you ship a real-world optimisation project, a
one-line note in the issue tracker would make the author's week.
