# Your Learning Progress

This is my **personal progress tracker** for working through the `cp-deep-dive`
curriculum. 


## **How to use it.** 
> Fork the repo, clone your fork, open `PROGRESS.md` in
> your editor or directly on GitHub, and tick boxes / fill in dates and notes
> as you go. 


## Learner profile

- Name / handle: Luiza Santos / luizamfsantos
- Started on (YYYY-MM-DD): 2026-12-10
- Background (prior CP / OR / solver experience): Yes
- Primary language you already know well (Python / other / neither): Python
- Goal for this curriculum (career / research / hobby / specific project): Learn

## Time budget at a glance

Read `README.md` for the full breakdown. Rough targets below; actual time
varies by prior exposure.

| Phase | Chapters | Target hours |
|---|---|---|
| 1 — intuition & vocabulary | 01, 02 | 5 |
| 2 — core modelling | 04, 05, 06 | 9 |
| 3 — bridges | 07, 08 | 4 |
| 4 — scheduling patterns | 09, 10 | 6 |
| 5 — NSP v1→v2→v3 | 11, 12, 13 | 14 |
| 6 — spec-driven app design | 14 | 4 |
| 7 — production app | 15, 16, 17 | 15 |
| — exercises (across phases) | | +20-30 |
| — reading (papers, docs) | | +5-10 |
| **Total** | | **~90-110 h** |

Chapters 3 and 18 were Kotlin-only and were removed ([ADR 0005](docs/adr/0005-drop-kotlin.md)); the other numbers are unchanged.

## Chapter tracker

For each chapter:
- tick **Read**  when you finished the chapter's `docs/chapters/NN-*.md`
- tick **Python** when you ran the chapter's `apps/py-cp-sat/chNN-*/` code
- tick **Exercises** once you have a working answer for every exercise
- fill **Hours** with the number of hours you spent on this chapter
- use **Notes** for questions, "aha" moments, gotchas you want to remember

| #   | Chapter                             | Read | Python | Exercises | Hours | Notes |
| --- | ----------------------------------- | ---- | ------ | --------- | ----- | ----- |
| 01  | What is constraint programming?     | [ ]  | n/a    | n/a       |       |       |
| 02  | Hello, CP-SAT                       | [ ]  | [ ]    | [ ]       |       |       |
| 04  | Classic puzzles                     | [ ]  | [ ]    | [ ]       |       |       |
| 05  | Optimization: objectives, bounds    | [ ]  | [ ]    | [ ]       |       |       |
| 06  | Global constraints tour             | [ ]  | [ ]    | [ ]       |       |       |
| 07  | MiniZinc tour                       | [ ]  | n/a    | [ ]       |       |       |
| 08  | MiniZinc prototype, then port       | [ ]  | [ ]    | [ ]       |       |       |
| 09  | Job-shop scheduling                 | [ ]  | [ ]    | [ ]       |       |       |
| 10  | Calendar, shifts, transitions       | [ ]  | [ ]    | [ ]       |       |       |
| 11  | NSP v1 — hard constraints           | [ ]  | [ ]    | [ ]       |       |       |
| 12  | NSP v2 — soft constraints, fairness | [ ]  | [ ]    | [ ]       |       |       |
| 13  | NSP v3 — benchmarks & tuning        | [ ]  | [ ]    | [ ]       |       |       |
| 14  | Spec-driven design                  | [ ]  | n/a    | [ ]       |       |       |
| 15  | FastAPI backend                     | [ ]  | [ ]    | [ ]       |       |       |
| 16  | Web UI (Vite + React)               | [ ]  | n/a    | [ ]       |       |       |
| 17  | Containerize & deploy               | [ ]  | [ ]    | [ ]       |       |       |

## Exercise log

Keep a short note for each exercise you finish. Example format:

```
2026-05-02  ch04 ex-4.1 (n-queens symmetry breaking)
  - Tried lex_leq on rows; cut symmetric solutions by 8×
  - Question: why does lex_leq propagate weaker than lex_less?
```

Your entries below:

```




```

## Reflections

At the end of each phase, write a short paragraph:
- What clicked?
- What is still fuzzy?
- What would you do differently on a re-read?

### After Phase 1 (intuition)


### After Phase 2 (core modelling)


### After Phase 3 (bridges)


### After Phase 4 (scheduling patterns)


### After Phase 5 (NSP)


### After Phase 6 (spec)


### After Phase 7 (app)


## Finished

- Finished on (YYYY-MM-DD):
- Total hours (sum of the per-chapter column + exercises + reading):
- One-sentence summary of what you can now build that you couldn't before:
