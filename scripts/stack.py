#!/usr/bin/env python3
"""Keep the branches of stacked pull requests up to date with each other (SCI-061, SCI-062).

GitHub won't merge a stack when a branch lacks commits from the branch its pull request is based on.

stack.py check          Reads what git gives a pre-push hook on stdin. Exits 1 if the push would leave
                        an open pull request's branch behind its base. Run by .githooks/pre-push.
stack.py sync [--main]  Merges each branch of the current branch's stack into the ones based on it,
                        then pushes them together. --main merges main into the lowest one first.
"""

import json
import subprocess
import sys

MAIN = "main"


class Unavailable(Exception):
    """GitHub or git could not be asked."""


def run(*command, ok=(0,)):
    try:
        done = subprocess.run(command, capture_output=True, text=True, encoding="utf-8", timeout=60)
    except (OSError, subprocess.TimeoutExpired) as error:
        raise Unavailable(str(error)) from error
    if done.returncode not in ok:
        raise Unavailable(f"{' '.join(command[:3])}: {done.stderr.strip()}")
    return done


def git(*arguments, ok=(0,)):
    return run("git", *arguments, ok=ok)


def pull_requests():
    """Open pull requests from this repository, after fetching their branches."""
    fields = "number,headRefName,baseRefName,isDraft,isCrossRepository"
    listed = run("gh", "pr", "list", "--state", "open", "--limit", "200", "--json", fields)
    git("fetch", "--quiet", "origin")
    return [pr for pr in json.loads(listed.stdout) if not pr["isCrossRepository"]]


def tip(ref):
    return git("rev-parse", "--verify", "--quiet", f"{ref}^{{commit}}", ok=(0, 1)).stdout.strip()


def contains(newer, older):
    return git("merge-base", "--is-ancestor", older, newer, ok=(0, 1)).returncode == 0


def check(lines):
    pushed = {}
    for line in lines:
        _, sha, remote_ref, _ = line.split()
        if remote_ref.startswith("refs/heads/") and set(sha) != {"0"}:
            pushed[remote_ref.removeprefix("refs/heads/")] = sha
    if not pushed:
        return 0
    behind = []
    for pr in pull_requests():
        head, base = pr["headRefName"], pr["baseRefName"]
        if base == MAIN or not {head, base} & pushed.keys():
            continue
        head_tip = pushed.get(head) or tip(f"origin/{head}")
        base_tip = pushed.get(base) or tip(f"origin/{base}")
        if head_tip and base_tip and not contains(head_tip, base_tip):
            behind.append(f"  #{pr['number']}: {head} would be behind {base}")
    if not behind:
        return 0
    print("pre-push: this would block the stack from merging, so nothing was pushed.", file=sys.stderr)
    print("\n".join(behind), file=sys.stderr)
    print("Run `make stack-sync` to update and push the stack together.", file=sys.stderr)
    print("To push anyway: git push --no-verify", file=sys.stderr)
    return 1


def stack_of(branch, prs):
    """The pull requests of the stack holding `branch`, each after the one it is based on."""
    by_head = {pr["headRefName"]: pr for pr in prs}
    if branch not in by_head:
        return []
    seen = {branch}
    while (below := by_head[branch]["baseRefName"]) in by_head and below not in seen:
        seen.add(below)
        branch = below
    ordered, waiting = [], [by_head[branch]]
    while waiting:
        pr = waiting.pop(0)
        if pr not in ordered:
            ordered.append(pr)
            waiting += [other for other in prs if other["baseRefName"] == pr["headRefName"]]
    return ordered


def newest(branch):
    """The branch's tip, counting commits not pushed yet. None if it and GitHub have diverged."""
    local, remote = tip(f"refs/heads/{branch}"), tip(f"refs/remotes/origin/{branch}")
    if not local or contains(remote, local):
        return remote
    return local if contains(local, remote) else None


def merge(branch, onto, base, base_tip):
    """A commit merging `base` into `branch`, made without a checkout. None on a conflict."""
    merged = git("merge-tree", "--write-tree", "--name-only", onto, base_tip, ok=(0, 1))
    if merged.returncode:
        return None
    message = f"Merge branch '{base}' into {branch}"
    tree = merged.stdout.split()[0]
    return git("commit-tree", tree, "-p", onto, "-p", base_tip, "-m", message).stdout.strip()


def move_local(branch, current, sha):
    if branch == current:
        git("merge", "--quiet", "--ff-only", sha)
    else:
        git("branch", "--quiet", "--no-track", "--force", branch, sha)


def sync(with_main):
    current = git("branch", "--show-current").stdout.strip()
    if git("status", "--porcelain", "--untracked-files=no").stdout.strip():
        print("stack-sync: commit or stash your changes first.", file=sys.stderr)
        return 1
    stack = stack_of(current, pull_requests())
    if not stack:
        print(f"stack-sync: {current or 'this commit'} has no open pull request.", file=sys.stderr)
        return 1
    tips = {MAIN: tip(f"origin/{MAIN}")}
    for pr in stack:
        branch = pr["headRefName"]
        tips[branch] = newest(branch)
        if not tips[branch]:
            print(f"stack-sync: {branch} here and on GitHub have diverged. Fix that first.", file=sys.stderr)
            return 1
    conflict = None
    for pr in stack:
        branch, base = pr["headRefName"], pr["baseRefName"]
        if base not in tips or (base == MAIN and not with_main) or contains(tips[branch], tips[base]):
            continue
        merged = merge(branch, tips[branch], base, tips[base])
        if not merged:
            conflict = (branch, base)
            break
        tips[branch] = merged

    # Kept locally even on a conflict, so that merging by hand meets the same one.
    changed = []
    for pr in stack:
        branch = pr["headRefName"]
        if tips[branch] != tip(f"refs/remotes/origin/{branch}"):
            changed.append(pr)
            if tips[branch] != tip(f"refs/heads/{branch}"):
                move_local(branch, current, tips[branch])
    if conflict:
        branch, base = conflict
        if base == MAIN:
            base = f"origin/{MAIN}"
        print(f"stack-sync: {base} conflicts with {branch}, so nothing was pushed. Run:", file=sys.stderr)
        print(f"  git switch {branch} && git merge {base}", file=sys.stderr)
        print("then fix the conflict, commit, and run stack-sync again.", file=sys.stderr)
        return 1
    if not changed:
        print("stack-sync: every branch is already up to date.")
        return 0
    refs = [f"{tips[pr['headRefName']]}:refs/heads/{pr['headRefName']}" for pr in changed]
    git("push", "--quiet", "--atomic", "origin", *refs)
    for pr in changed:
        note = "draft, so no app tests" if pr["isDraft"] else "ready, so its checks run again"
        print(f"  pushed {pr['headRefName']} (#{pr['number']}: {note})")
    return 0


def main(arguments):
    if arguments == ["check"]:
        try:
            return check(sys.stdin)
        except Unavailable as error:
            print(f"pre-push: could not check the stack, pushing anyway ({error}).", file=sys.stderr)
            return 0
    if arguments in (["sync"], ["sync", "--main"]):
        try:
            return sync("--main" in arguments)
        except Unavailable as error:
            print(f"stack-sync: {error}", file=sys.stderr)
            return 1
    print("usage: stack.py check < pre-push-input | stack.py sync [--main]", file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
