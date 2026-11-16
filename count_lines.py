#!/usr/bin/env python3
"""Count code, comment, blank, and total lines across all .java files in the repo.

A line counts as:
  - code    if it contains any non-comment, non-whitespace text
            (including lines with code followed by a trailing comment)
  - comment if it contains only comment text (// or /* ... */)
  - blank   if it is empty or whitespace only
"""

import argparse
import os
import sys

SKIP_DIRS = {".git", "build", "out", "bin"}


def classify_lines(text):
    """Return (code, comment, blank) line counts for Java source text."""
    code = comment = blank = 0
    in_block = False

    for line in text.splitlines():
        if not line.strip():
            if in_block:
                comment += 1
            else:
                blank += 1
            continue

        has_code = False
        has_comment = in_block
        i, n = 0, len(line)
        in_str = None  # '"' or "'" while inside a literal

        while i < n:
            ch = line[i]
            if in_block:
                if line.startswith("*/", i):
                    in_block = False
                    i += 2
                else:
                    i += 1
            elif in_str:
                if ch == "\\":
                    i += 2
                elif ch == in_str:
                    in_str = None
                    i += 1
                else:
                    i += 1
            elif line.startswith("//", i):
                has_comment = True
                break
            elif line.startswith("/*", i):
                in_block = True
                has_comment = True
                i += 2
            else:
                if ch in "\"'":
                    in_str = ch
                if not ch.isspace():
                    has_code = True
                i += 1

        if has_code:
            code += 1
        elif has_comment:
            comment += 1
        else:
            blank += 1

    return code, comment, blank


def java_files(root):
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in SKIP_DIRS)
        for name in sorted(filenames):
            if name.endswith(".java"):
                yield os.path.join(dirpath, name)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("root", nargs="?",
                        default=os.path.dirname(os.path.abspath(__file__)),
                        help="directory to scan (default: repo root)")
    parser.add_argument("-v", "--verbose", action="store_true",
                        help="print per-file counts")
    args = parser.parse_args()

    totals = [0, 0, 0]
    files = 0
    for path in java_files(args.root):
        with open(path, encoding="utf-8", errors="replace") as f:
            counts = classify_lines(f.read())
        files += 1
        for k in range(3):
            totals[k] += counts[k]
        if args.verbose:
            rel = os.path.relpath(path, args.root)
            print(f"{counts[0]:7} {counts[1]:7} {counts[2]:7} {sum(counts):7}  {rel}")

    code, comment, blank = totals
    if args.verbose:
        print()
    print(f"Java files:     {files}")
    print(f"Code lines:     {code}")
    print(f"Comment lines:  {comment}")
    print(f"Blank lines:    {blank}")
    print(f"Total lines:    {code + comment + blank}")


if __name__ == "__main__":
    sys.exit(main())
