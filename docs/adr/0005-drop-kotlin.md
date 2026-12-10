# ADR 0005 — Drop Kotlin

**Status:** accepted
**Date:** 2026-12-10
**Deciders:** maintainer

## Context

Kotlin was in the project for two reasons: dual-language parity (ADR 0004) and
the `cpsat-kt` DSL as a publishable artifact (ADR 0001). Keeping two languages
in lockstep, plus a wrapper library, plus a JVM toolchain (JDK 25, Gradle), is
out of proportion for a single learner. The cost has grown faster than the
learning value.

## Decision

Remove all Kotlin/JVM code from the repo. The project continues with Python +
OR-Tools CP-SAT, with MiniZinc as a teaching companion.

This is not a permanent ban on other languages. A different language may be
added later through a new ADR. What is dropped here is dual-language parity as
a *current* requirement, not the idea of comparing languages.

Removed scope (about 158 files):
- `libs/cpsat-kt/`
- `apps/kt-cp-sat/`, `apps/kt-api/`
- `apps/alt-solver/` (Timefold and Choco ports)
- `benchmarks/runner/`
- Gradle build files and wrapper
- the Kotlin job in `.github/workflows/ci.yml` and the JDK/Gradle steps in
  `.github/workflows/release.yml`

The deletion was carried out on 2026-12-10, after this ADR was accepted. The last commit containing the Kotlin code is tagged `kotlin-archive`. Chapters 3 and 18 were deleted and the other chapter numbers were kept; the NSP spec was amended to v2.0.

## Alternatives considered
- **Keep Kotlin as optional extra:** rejected — optional code still has to be
  built, tested and kept in sync, and it would drift.
- **Keep only the JVM alt-solvers (Timefold, Choco):** rejected — they are
  Kotlin too, and they depend on the shared instance format and benchmark
  runner, which are going away.
- **Archive instead of delete:** accepted as part of the decision. Tag or
  branch the last commit that contains the Kotlin code (`kotlin-archive`) so
  the work stays recoverable.

## Consequences
- **Positive:** about half the maintenance; one toolchain (uv); simpler CI; no
  JDK or Gradle upgrades to track.
- **Negative:**
  - `cpsat-kt` is abandoned, including its tests and the idea of publishing it.
  - No Python-vs-Kotlin comparison, which was the main teaching device of
    ADR 0004.
  - No Ktor twin backend, so the NSP app is FastAPI plus the web frontend only.
  - No Timefold or Choco comparison and no cross-solver benchmark runner. If
    benchmarks are wanted, they need a Python replacement.
- **Docs and spec that must change:**
  - `docs/plan.md`: chapters assume both languages; Phase 7 assumes twin
    backends.
  - `docs/chapters/*`: Kotlin sections and exercises.
  - `docs/knowledge/cpsat-kt/`: the whole area goes.
  - `specs/nsp-app/`: describes the Ktor backend, so it needs a version bump
    before any app code follows it.
  - `README.md`, `CHANGELOG.md`, `PROGRESS.md`, and `NOTICE`/`CITATION.cff` where
    they mention Kotlin.
- **Neutral:** MiniZinc stays. Adding a different language later is possible
  and needs its own ADR.

## References
- ADR 0001 — `cpsat-kt` as a first-class artifact (superseded by this ADR)
- ADR 0002 — Tool-stack lock-in for plan v0.2 (Kotlin parts superseded)
- ADR 0003 — Spec-driven development for the NSP app (Kotlin parts superseded)
- ADR 0004 — Dual-language parity (superseded by this ADR)
- ADR 0006 — No AI assistance (its exception covers this removal)
