#!/usr/bin/env bash
# Installs agent skills via the `skills` CLI (requires Node.js/npx).
# READ the SKILL.md of each skill before running; third-party skills are instructions your agent follows.
set -euo pipefail

# Design: anti-slop (taste-skill). Install names come from the repo README.
npx skills add https://github.com/Leonxlnx/taste-skill --skill "design-taste-frontend"
npx skills add https://github.com/Leonxlnx/taste-skill --skill "imagegen-frontend-mobile"
npx skills add https://github.com/Leonxlnx/taste-skill --skill "full-output-enforcement"

# Writing: remove AI patterns from copy, README, release notes (prose-focused).
npx skills add https://github.com/cursor/plugins --skill unslop

# Code: remove AI slop from diffs (code mode). Optional alternative to the above.
# npx -y skills add anntnzrb/agents --skill unslop --agent claude-code

# Discover more skills: browse https://skills.sh or run `npx skills --help` to see if your CLI has a find/search command.

# Security (optional): Strix, an AI pentest agent. Needs Docker, Python 3.12+, an LLM key. Only run on code you own.
#   pipx install strix-agent
#   export STRIX_LLM="<provider/model>" LLM_API_KEY="<key>"
#   strix --target ./

echo "Done. Review the installed SKILL.md files before use."
