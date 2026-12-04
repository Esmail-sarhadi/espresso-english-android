#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Remove every episode of one source (takedown / licence withdrawal) in one command.

  python tools/remove_source.py --source english-we-speak          # dry run
  python tools/remove_source.py --source english-we-speak --apply  # delete + covers + re-review

`--source` matches the `source` field in episodes.json (see docs/CONTENT-LICENSES.md for the ids).
"""
import argparse
import json
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CONTENT = os.path.join(HERE, "..", "app", "src", "main", "assets", "content", "episodes.json")
COVERS = os.path.join(HERE, "..", "app", "src", "main", "assets", "covers")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--source", required=True)
    ap.add_argument("--apply", action="store_true")
    args = ap.parse_args()

    with open(CONTENT, encoding="utf-8") as f:
        episodes = json.load(f)
    hits = [e for e in episodes if e.get("source") == args.source]
    if not hits:
        known = sorted({e.get("source", "") for e in episodes})
        print(f"no episodes with source='{args.source}'. known sources: {known}")
        sys.exit(2)
    print(f"{len(hits)} episodes of '{args.source}' ({len(episodes)} total):")
    for e in hits[:10]:
        print(f"  {e['id']}  {e['title'][:70]}")
    if len(hits) > 10:
        print(f"  … and {len(hits) - 10} more")
    if not args.apply:
        print("dry run; add --apply to delete")
        return

    keep = [e for e in episodes if e.get("source") != args.source]
    with open(CONTENT, "w", encoding="utf-8") as f:
        json.dump(keep, f, ensure_ascii=False, separators=(",", ":"))
    removed_covers = 0
    for e in hits:
        p = os.path.join(COVERS, f"{e['id']}.png")
        if os.path.exists(p):
            os.remove(p)
            removed_covers += 1
    print(f"removed {len(hits)} episodes, {removed_covers} covers -> {len(keep)} remain")
    r = subprocess.run([sys.executable, os.path.join(HERE, "review_content.py")], capture_output=True, text=True)
    print(r.stdout)
    sys.exit(r.returncode)


if __name__ == "__main__":
    main()
