# ADR 0006 — No AI assistance

**Status:** accepted
**Date:** 2026-12-10
**Deciders:** maintainer

## Context

The goal of this repo is for the maintainer to become a practitioner of
Constraint Programming. Mastery comes from writing and debugging the models
yourself. Most of the existing content was written with an AI agent, and the
repo was wired up for it (instruction files, memory, MCP, hooks). That tooling
was removed in commit `3707945`.

## Decision

Do not use AI on this project: not for code, not for docs, not for
explanations. No agent configuration, memory, MCP server or hook belongs in the
repo.

**One exception:** AI may be used to carry out the Kotlin removal described in
ADR 0005. That covers deleting the Kotlin code and updating the docs, CI and
spec that refer to it. Once that work has landed, the exception is spent and
the policy applies without exceptions. The removal landed on 2026-12-10, so the
exception is spent as of that commit.

## Alternatives considered
- **AI for explanations only:** rejected — the maintainer wants to build the
  understanding without it.
- **AI for boilerplate only:** rejected — the line between boilerplate and
  learning is blurry, and a blurry rule gets broken.
- **Keep the tooling in the repo but unused:** rejected — dead config is clutter
  and invites accidental use.
- **No exception, remove Kotlin by hand:** rejected — about 158 files plus the
  doc fixes is mechanical work with no learning value.

## Consequences
- **Positive:** every line written after this point is understood and written
  by the maintainer.
- **Negative:**
  - Slower progress, and no quick answer when stuck.
  - The existing chapters, specs and code were largely AI-written. They are not
    re-authored retroactively. Treat them as reference material to read
    critically, check against official docs, and rewrite as you learn.
- **Neutral:** the knowledge docs stay as plain markdown, and the repo's license
  and contribution rules are unchanged.
- This ADR, ADR 0005 and the Kotlin removal are the last AI-assisted changes.

## References
- ADR 0005 — Drop Kotlin
- Commit `3707945` — remove AI agent tooling and QMD
