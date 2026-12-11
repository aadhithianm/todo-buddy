# AGENTS.md — read this first, every session

Project: **TaskBuddy** (Plan • Focus • Grow). A free, offline, Android to-do app for college students, with an animated pet companion, deep theming, widgets, and streaks.

## Mission
Build a to-do app that feels better than the premium-gated ones: no task/category limits, no paywalled themes or widgets, no ads, no account, no network. A pet reacts to what the user does and keeps them coming back.

## Hard constraints (never violate)
1. **minSdk 29 (Android 10+)**, targetSdk = latest stable.
2. **Fully local.** Room + DataStore. The manifest must NOT declare `INTERNET`.
3. **Lightweight.** Budgets in `docs/06-PERFORMANCE.md` are release gates, not suggestions.
4. **Native Kotlin + Jetpack Compose + Material 3.** No WebView, no three.js, no cross-platform framework.
5. **applicationId** is `io.github.<github-username>.taskbuddy`; ask the owner for the username in M0 (permanent once released).
6. **Original art only.** Never copy characters/art from other apps. The reference screenshot is *style direction only*.
7. **No dark patterns.** No guilt-tripping, no fake urgency, no paywalls, no tracking.

## How to work
- Work **one milestone at a time** from `docs/09-ROADMAP.md`. Do not start the next until acceptance criteria pass.
- Before coding a milestone: write a short plan (files to touch, risks, questions). Ask the human only about real ambiguities; otherwise decide, and record the decision in `docs/00-DECISIONS.md`.
- Small, reviewable commits. Conventional commit messages.
- After each milestone run: `./gradlew testDebugUnitTest lintDebug assembleDebug` and fix everything. Report results honestly, including failures.
- **Verify, don't recall.** Library versions, APIs, and Gradle plugin syntax change. Check current official docs or the dependency's latest stable release. Never pin a version from memory. Use `gradle/libs.versions.toml`.
- Business logic (streaks, reminder scheduling, pet mood) lives in **pure Kotlin classes with an injected `Clock`** and has unit tests. UI stays thin.

## Definition of done (every task)
- Builds, lints clean, tests pass.
- Works at font scale 1.3x, TalkBack labels present, touch targets ≥ 48dp.
- Respects reduce-motion (system animator scale 0 and in-app toggle).
- No new dependency without a one-line justification in the PR/commit and a size check.
- No dead code, no commented-out code, no TODO without an issue reference, no placeholder text.

## Anti-slop rules (code)
- No comments that restate the code. Comment only *why*.
- No defensive null-checks or try/catch around things that cannot fail.
- No generic names (`Helper`, `Manager`, `Utils`, `data1`). Name by domain.
- No premature abstraction: no interface with one implementation unless needed for a test seam.
- No `material-icons-extended` (huge). Use only the vector icons actually used.
- No copy-pasted boilerplate screens. Share composables from the design system.
- Run the deslop/unslop pass (see `docs/10-SKILLS-AND-TOOLS.md`) before declaring a milestone done.

## Anti-slop rules (design and copy)
Follow `docs/03-DESIGN-GUIDE.md` exactly. Use design tokens only; no hardcoded colors, sizes, or durations in composables. Pet messages follow `docs/04-PET-SYSTEM.md` tone rules.

## When unsure
Stop and ask. A wrong guess on streak rules, data model, or permissions costs more than a question.

## Doc map
`docs/00-DECISIONS.md` decisions and open questions · `01-PRD` product · `02-ARCHITECTURE` · `03-DESIGN-GUIDE` · `04-PET-SYSTEM` · `05-STREAKS-REMINDERS` · `06-PERFORMANCE` · `07-SECURITY` · `08-RELEASE` · `09-ROADMAP` · `10-SKILLS-AND-TOOLS` · `11-DESIGN-REFERENCE` (+ `docs/reference/taskbuddy-board.png`)
