#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Annotate episodes.json with CEFR + accent derived from the source and the authored level.

Mapping (honest about the content, per management decision D5):
  beginner      -> A2-B1   (texts are too hard for a true A1)
  intermediate  -> B1-B2
  upper         -> B2-C1
  advanced      -> C1
Accent by source:
  english-we-speak, 6min                      -> gb   (BBC)
  espresso, all-ears, culips, luke*           -> us   (*Luke is British but his 3 lessons were promo; none remain)
  reallife                                     -> mixed
  anything else                                -> us

Idempotent: re-running never changes values that already match.
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
CONTENT = os.path.join(HERE, "..", "app", "src", "main", "assets", "content", "episodes.json")

CEFR = {"beginner": "A2-B1", "intermediate": "B1-B2", "upper": "B2-C1", "advanced": "C1"}
ACCENT = {
    "english-we-speak": "gb", "6min": "gb",
    "reallife": "mixed",
}
DEFAULT_ACCENT = "us"

def main():
    with open(CONTENT, encoding="utf-8") as f:
        episodes = json.load(f)
    changed = 0
    for e in episodes:
        cefr = CEFR.get(e.get("level", ""), "B1-B2")
        accent = ACCENT.get(e.get("source", ""), DEFAULT_ACCENT)
        if e.get("cefr") != cefr or e.get("accent") != accent:
            e["cefr"] = cefr
            e["accent"] = accent
            changed += 1
    with open(CONTENT, "w", encoding="utf-8") as f:
        json.dump(episodes, f, ensure_ascii=False, separators=(",", ":"))
    by = {}
    for e in episodes:
        by.setdefault(e["cefr"], set()).add(e["accent"])
    print(f"annotated {changed} episodes")
    for k in sorted(by):
        print(f"  {k}: {sorted(by[k])}")
    sys.exit(0)

if __name__ == "__main__":
    main()
