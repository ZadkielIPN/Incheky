---
name: git-identity-policy
description: Enforce Incheky's Git authorship, commit-message, branch and history-integrity rules when preparing or reviewing Git changes.
---

# Git Identity Policy

## Before committing
- Inspect `git status`, the staged diff and the effective Git identity (`git config user.name`, `git config user.email`, and their origins).
- Do not guess, overwrite or silently change the developer's configured name or email. If the identity is missing or unexpected, stop and ask the repository owner to correct it.
- Verify the author and committer identity that the proposed commit will use.
- Never add a Copilot or other AI tool as a co-author. Do not add `Co-authored-by` trailers for AI assistants.
- Do not fabricate human authorship or rewrite existing authorship metadata.

## Commit rules
- Do not commit unless explicitly requested.
- Use a concise, meaningful commit message describing the actual change.
- Stage only files relevant to the requested task; inspect the staged diff before committing.
- Do not include secrets, local environment files, generated build output, IDE state, logs, uploads or database dumps.
- Do not amend, rebase, squash, reset, force-push or rewrite shared history without explicit approval.
- Never disable repository protections, CI checks or audit controls to make a commit succeed.

## Hooks and automation
- Respect repository hooks and CI checks. Do not bypass hooks with `--no-verify` or equivalent.
- If a hook fails, inspect and report the failure; do not suppress it or edit the hook to bypass policy.
- Do not install or alter global Git configuration as a side effect.

## Review
Before a commit, report the selected files, author identity (without exposing secrets), commit message and checks that will run. Afterward, report the resulting commit SHA and verification status.
