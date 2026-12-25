# Git Convention

This repository uses focused, readable git history. Agents must be careful because the working tree may contain user changes.

## Before Any Git Action

Run:

```bash
git status --short
```

Rules:

- Treat existing uncommitted changes as user-owned unless you created them in this task.
- Do not stage user-owned files.
- Do not revert, reset, overwrite, or delete user-owned changes without explicit approval.
- If a user-owned change overlaps the file you must edit, read it and work with it.
- If overlap makes the task unsafe, stop and ask the user.

## Branch Names

When creating a branch, use the repository's Codex prefix:

```text
codex/<short-purpose>
```

Examples:

```text
codex/docs-agent-guidelines
codex/feature-language-selection
codex/fix-onboarding-navigation
codex/refactor-base-flow-helpers
```

Do not create or switch branches unless the user asked for branch work or the environment requires it for the task.

## Commit Messages

Use Conventional Commits:

```text
<type>(<scope>): <subject>
```

Allowed common types:

- `feat`: user-facing feature.
- `fix`: bug fix.
- `refactor`: internal code change without behavior change.
- `test`: test-only change.
- `docs`: documentation-only change.
- `chore`: maintenance.
- `build`: Gradle/build/config change.
- `ci`: CI workflow change.
- `perf`: performance improvement.

Recommended Android scopes:

- `base`
- `language`
- `onboarding`
- `splash`
- `main`
- `ads`
- `firebase`
- `di`
- `gradle`
- `agent`

Examples:

```text
docs(agent): add android project guidelines
feat(language): add language selection state
fix(onboarding): prevent duplicate navigation
refactor(base): isolate flow collection helper
test(main): cover view model loading state
build(gradle): update android plugin
```

Subject rules:

- Use imperative mood.
- Keep it short.
- Lowercase after the type.
- Do not end with a period.
- Use a body when behavior, migration risk, or verification details are not obvious.

## Staging

Stage only files related to the task:

```bash
git add AGENTS.md README.md docs/ARCHITECTURE.md
```

Before commit:

```bash
git diff --cached --stat
git diff --cached
```

Confirm the staged diff contains only the intended changes.

## Committing

Commit only after verification has been run or intentionally skipped with a clear reason.

```bash
git commit -m "docs(agent): add android project guidelines"
```

Do not amend a commit unless the user asked for history cleanup or you are fixing the commit you just created in the same task.

## Push, Pull Request, Merge, Rebase

Do not run these actions unless the user explicitly asks:

- `git push`
- pull request creation
- merge
- rebase
- force push
- branch deletion

If the user asks for one of these actions, inspect status first and explain any risk before proceeding.

## Final Handoff

Final responses should include:

- Files changed.
- Verification commands run.
- Any verification not run and why.
- Commit hash if a commit was created.
