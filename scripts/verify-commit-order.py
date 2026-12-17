#!/usr/bin/env python3
"""Enforce merge gate 7 from constitution v3.0.0.

Constitution v3.0.0 lets a feature's spec and its implementation share one pull request. The
precondition it protects is unchanged -- the spec must exist before the code it governs -- but
with both in one pull request, the only remaining evidence of that ordering is the order of the
commits. This script reads it.

The gate: every commit writing SPECIFICATION CONTENT precedes every commit writing PLATFORM
CODE, and no commit does both -- unless the commit DECLARES itself a correction and says why.

Strict ordering was the original rule and it did not survive the first feature. Twice it was
satisfied by rebasing, which proves only that history can be rewritten, and once it blocked a
correction that could not have been made earlier: an ambiguity in a contract that was invisible
until two implementations read it differently. Ordering was always a proxy for "the spec was not
retrofitted"; a declared, reasoned correction is better evidence than an order a rebase can fake.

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

# A spec commit may land after platform code if it DECLARES itself and says why. Ordering was
# only ever a proxy for "the spec was not retrofitted", and it is a weak one: a proxy that a
# rebase satisfies proves nothing about intent. It also fails on the honest case -- an ambiguity
# that is invisible until two implementations disagree cannot be specified in advance. So a
# correction is made visible rather than forbidden, and the reason is what a reviewer reads.
CORRECTION_TRAILER = "Gate-7: spec-correction"
REASON_PREFIX = "Reason:"
MIN_REASON = 40  # long enough that "Reason: fix" does not clear the bar


def has_trailer(body: str, trailer: str) -> bool:
    """True only if `trailer` begins a line of its own.

    A plain substring test is wrong and was caught by this gate rejecting the very commit that
    added this function: its message *discusses* the trailer in prose, which the substring test
    read as claiming it. A trailer is a line, not a mention.
    """
    return any(line.strip() == trailer or line.strip().startswith(trailer + " ")
               for line in body.splitlines())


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
    corrections: list[tuple[str, str, str]] = []
    first_code: tuple[str, str] | None = None

    for sha in shas:
        subject = run("log", "-1", "--format=%s", sha)
        body = run("log", "-1", "--format=%B", sha)
        files = [f for f in run("show", "--name-only", "--format=", sha).split("\n") if f]
        kinds = {classify(f) for f in files}
        short = sha[:9]

        if has_trailer(body, RELOCATION_TRAILER):
            continue  # declared relocation: exempt from both rules

        if has_trailer(body, CORRECTION_TRAILER):
            reason = ""
            for line in body.splitlines():
                if line.strip().startswith(REASON_PREFIX):
                    reason = body.split(REASON_PREFIX, 1)[1]
                    reason = reason.split("Co-Authored-By")[0].strip()
                    break
            if len(reason) < MIN_REASON:
                problems.append(
                    f"{short} {subject}\n"
                    f"      claims {CORRECTION_TRAILER} but gives no usable reason.\n"
                    f"      A declared correction needs a '{REASON_PREFIX}' line of at least "
                    f"{MIN_REASON} characters saying why this could not have been known "
                    f"earlier.\n"
                    f"      The declaration is the whole safeguard; an empty one is worse than "
                    f"the rule it replaced."
                )
            else:
                corrections.append((short, subject, " ".join(reason.split())))
            continue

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
    if corrections:
        # Printed, never silent. A correction that nobody reads is the failure mode the
        # declaration is meant to replace.
        print(f"\n{len(corrections)} declared spec correction(s) after code — review each:")
        for short, subject, reason in corrections:
            print(f"  {short} {subject}")
            print(f"      {reason}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
