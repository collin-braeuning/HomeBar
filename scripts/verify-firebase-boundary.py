#!/usr/bin/env python3
"""Fails when Firebase gets outside its boundary (SHL-064).

The files that may import Firebase are the table under "The boundary" in
specs/contracts/diagnostics.md. It also fails on an Analytics package, a Crashlytics user id
(SHL-062) and a committed file that turns on the reporting test build (SCI-064). It reads what the
build files list, not what they resolve to.
"""

import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CONTRACT = "specs/contracts/diagnostics.md"

# The one Makefile target that turns each platform's flag on.
FLAG_TARGETS = ("ios-reporting-test", "android-reporting-test")

SWIFT_IMPORT = re.compile(
    r"^\s*(?:@\w+(?:\([^)]*\))?\s+)*(?:(?:public|package|internal|fileprivate|private)\s+)?"
    r"import\s+(?:(?:struct|class|enum|protocol|typealias|func|let|var)\s+)?Firebase\w*"
)
KOTLIN_FIREBASE = re.compile(r"\bcom\.google\.firebase\.")
USER_ID = re.compile(r"\b(?:setUserID|setUserId|setUserIdentifier)\b|\.userID\s*=")
ANALYTICS = re.compile(r"(?i)analytics")
FLAG_ON_ANYWHERE = re.compile(r"REPORTING_TEST|reportingTest|reporting-test")
FLAG_ON_IN_GRADLE = re.compile(
    r"-PreportingTest|\breportingTest\s*=\s*true\b|\"REPORTING_TEST\"\s*,\s*\"true\""
    r"|(?:extra|ext)\s*[\[.(]\s*\"?reportingTest"
)


def code_lines(path, text):
    """The numbered lines of a file, without its comments."""
    if path.endswith((".swift", ".kt", ".java", ".kts")):
        # Block comments keep their line breaks, so the numbers stay right.
        text = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group().count("\n"), text, flags=re.S)
        marker = r"(?:^|(?<=\s))//.*"
    else:
        marker = r"(?:^|(?<=\s))#.*"
    return [(n, re.sub(marker, "", line)) for n, line in enumerate(text.splitlines(), 1)]


def allowed_files(contract):
    section = contract.split("\n## The boundary\n", 1)
    if len(section) != 2:
        return set()
    table = section[1].split("\n## ", 1)[0]
    return set(re.findall(r"^\| (?:iOS|Android) \| `([^`]+)` \|", table, flags=re.M))


def problems(files, allowed):
    """`files` maps a path from the repository root to its text."""
    found = []
    for path, text in sorted(files.items()):
        name = path.rsplit("/", 1)[-1]
        swift = path.endswith(".swift")
        jvm = path.endswith((".kt", ".java"))
        gradle = name.endswith((".gradle", ".gradle.kts", ".versions.toml"))
        ios_build = path.startswith("ios/") and (
            name == "project.yml" or name.endswith((".pbxproj", ".xcconfig", ".xcscheme"))
        )
        properties = name == "gradle.properties"
        workflow = path.startswith(".github/")
        target = None
        for number, line in code_lines(path, text):
            where = f"{path}:{number}"
            if name == "Makefile":
                rule = re.match(r"([A-Za-z][\w-]*):(?!=)", line)
                if rule:
                    target = rule.group(1)
                elif line and not line[0].isspace():
                    target = None
                if not rule and target not in FLAG_TARGETS and re.search(
                    r"REPORTING_TEST|reportingTest", line
                ):
                    found.append(f"{where}: only {' and '.join(FLAG_TARGETS)} may turn the test build on")
            if path not in allowed and (
                (swift and SWIFT_IMPORT.search(line)) or (jvm and KOTLIN_FIREBASE.search(line))
            ):
                found.append(f"{where}: Firebase outside the files {CONTRACT} lists")
            if (swift or jvm) and USER_ID.search(line):
                found.append(f"{where}: sets a user id, and no report may be tied to a person")
            if (gradle or ios_build) and ANALYTICS.search(line):
                found.append(f"{where}: lists an Analytics package")
            if (
                ((ios_build or properties or workflow) and FLAG_ON_ANYWHERE.search(line))
                or (gradle and FLAG_ON_IN_GRADLE.search(line))
            ):
                found.append(f"{where}: turns on the reporting test build")
    return found


def repository_files():
    listed = subprocess.run(
        ["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard"],
        cwd=ROOT, check=True, capture_output=True, text=True,
    ).stdout.split("\0")
    wanted = (
        ".swift", ".kt", ".java", ".gradle", ".kts", ".toml", ".properties", ".pbxproj",
        ".xcconfig", ".xcscheme", ".yml", ".yaml",
    )
    files = {}
    for path in listed:
        if not (path == "Makefile" or path.startswith(("ios/", "android/", ".github/")) and path.endswith(wanted)):
            continue
        if (ROOT / path).is_file():
            files[path] = (ROOT / path).read_text(encoding="utf-8")
    return files


def main():
    allowed = allowed_files((ROOT / CONTRACT).read_text(encoding="utf-8"))
    if not allowed:
        print(f"verify-firebase-boundary: no table under 'The boundary' in {CONTRACT}.")
        return 1
    files = repository_files()
    found = problems(files, allowed)
    for problem in found:
        print(problem)
    if found:
        return 1
    print(f"Firebase boundary holds: {len(allowed)} files may import it, {len(files)} checked.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
