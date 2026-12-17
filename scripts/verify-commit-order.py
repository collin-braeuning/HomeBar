#!/usr/bin/env python3
"""Enforce merge gate 7 from constitution v3.0.0.

Constitution v3.0.0 lets a feature's spec and its implementation share one pull request. The
precondition it protects is unchanged -- the spec must exist before the code it governs -- but
with both in one pull request, the only remaining evidence of that ordering is the order of the
commits. This script reads it.

The gate: every commit writing SPECIFICATION CONTENT precedes every commit writing PLATFORM
CODE, and no commit does both.

Two exemptions, both found by applying the gate to feature 002 rather than by reading it:

  * Work-tracking files -- tasks.md, checklists/ -- track progress rather than specify
    behaviour. Their checkboxes are expected to change during implementation, and forbidding
    that would mean either an unticked plan or a dishonest one.
  * A pure relocation commit, which must move specification files and update every reference
    to them together, because splitting it would leave the tree pointing at paths that do not
    exist. It declares itself with a `Gate-7: relocation` trailer and must change nothing
    beyond the move. The trailer is required rather than inferred: a commit claiming the
    exemption should have to say so where a reviewer reads it.

A NOTE ON SQUASH MERGES. This script reads history. Squash-merging a feature pull request
destroys the evidence and makes the gate unverifiable after the fact, which is why v3.0.0
records merge commits as a requirement rather than a preference. Nothing here can detect that
after it has happened; it is a repository setting, not a check.

Run against a branch, not a working tree: it compares HEAD to the merge base with the default
branch. Running it mid-feature from a dirty checkout proves nothing, which is why it is wired
into CI rather than into `make test`.
"""

from __future__ import annotations

import subprocess
import sys

DEFAULT_BASE = "origin/main"

# Specification content: these state what the software must do, so writing one after the code
# is the retrofit the gate exists to catch.
SPEC_FILES = ("spec.md", "plan.md", "research.md", "data-model.md", "quickstart.md")
SPEC_DIR_MARKER = "/contracts/"

# Exempt: progress tracking, not specification.
WORK_TRACKING = ("tasks.md",)
WORK_TRACKING_DIR_MARKER = "/checklists/"

RELOCATION_TRAILER = "Gate-7: relocation"


def run(*args: str) -> str:
    return subprocess.run(
        ["git", *args], check=True, capture_output=True, text=True
    ).stdout.strip()


def classify(path: str) -> str:
    """spec | work | code -- in that order of precedence."""
    if not path.startswith("specs/") and not path.startswith(".specify/"):
        return "code"
    name = path.rsplit("/", 1)[-1]
    if name in WORK_TRACKING or WORK_TRACKING_DIR_MARKER in path:
        return "work"
    if name in SPEC_FILES or SPEC_DIR_MARKER in path or path.endswith(".md"):
        return "spec"
    # A JSON fixture or schema under specs/ is contract material.
    return "spec"


def main() -> int:
    base = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_BASE
    try:
        merge_base = run("merge-base", base, "HEAD")
    except subprocess.CalledProcessError:
        print(
            f"verify-commit-order: cannot resolve {base}; is the remote fetched?",
            file=sys.stderr,
        )
        return 2

    shas = run("rev-list", "--reverse", f"{merge_base}..HEAD").split()
    if not shas:
        print("verify-commit-order: no commits on this branch; nothing to check.")
        return 0

    problems: list[str] = []
    first_code: tuple[str, str] | None = None

    for sha in shas:
        subject = run("log", "-1", "--format=%s", sha)
        body = run("log", "-1", "--format=%B", sha)
        files = [f for f in run("show", "--name-only", "--format=", sha).split("\n") if f]
        kinds = {classify(f) for f in files}
        short = sha[:9]

        if RELOCATION_TRAILER in body:
            continue  # declared relocation: exempt from both rules

        has_spec, has_code = "spec" in kinds, "code" in kinds

        if has_spec and has_code:
            problems.append(
                f"{short} {subject}\n"
                f"      mixes specification content with platform code in one commit.\n"
                f"      spec: {', '.join(f for f in files if classify(f) == 'spec')}\n"
                f"      code: {', '.join(f for f in files if classify(f) == 'code')}"
            )
        if has_code and first_code is None:
            first_code = (short, subject)
        if has_spec and first_code is not None:
            problems.append(
                f"{short} {subject}\n"
                f"      writes specification content after platform code landed in "
                f"{first_code[0]} ({first_code[1]}).\n"
                f"      Gate 7 reads commit order as the evidence that the spec was not "
                f"written to describe code already built."
            )

    if problems:
        print("verify-commit-order: FAILED (merge gate 7)", file=sys.stderr)
        for p in problems:
            print(f"  {p}", file=sys.stderr)
        print(
            "\n  If a spec defect was genuinely discovered during implementation, the spec "
            "change\n  still needs its own commit AND a note in the pull request explaining "
            "why it was\n  not knowable earlier. Principle I forbids revising a spec to "
            "describe built code.",
            file=sys.stderr,
        )
        return 1

    print(
        f"Commit order satisfies gate 7: {len(shas)} commits, "
        f"specification content precedes platform code."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
