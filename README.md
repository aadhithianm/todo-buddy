# TaskBuddy — AI agent kit

Everything an AI coding agent (Claude Code, Codex, Cursor, etc.) needs to build the app well.

## Use it
1. Create a new empty Git repo. Copy this kit's contents into the repo root.
2. Install skills: `bash scripts/install-skills.sh` (read the script first).
3. Open your agent in the repo. Paste `prompts/00-kickoff.md`.
4. Go milestone by milestone with `prompts/milestones.md`. Review each with `prompts/reviews.md`.
5. When ready to ship: follow `docs/08-RELEASE.md` and tag `v1.0.0`.

## You provide
- The original pet art (vector → Rive `.riv`). See `docs/04-PET-SYSTEM.md` for the contract.
- Your GitHub username (for the package id `io.github.<username>.taskbuddy`)
- Final palette choice (the agent proposes 3; you pick).
- GitHub repo + signing keystore secrets.

## Contents
- `AGENTS.md` / `CLAUDE.md` — standing rules for the agent
- `docs/` — product, architecture, design, pet system, streaks, performance, security, release, roadmap, tools
- `prompts/` — kickoff, per-milestone prompts, review prompts
- `.github/workflows/` — CI and signed-APK release templates
- `scripts/install-skills.sh` — installs the agent skills
