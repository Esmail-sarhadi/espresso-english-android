#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Content review for episodes.json.

Two jobs:
  1. `--report`  : flag titles / descriptions / labels that are unsafe for store review
                   (slurs, profanity, promo/meta episodes, source-label mismatches).
  2. `--remove`  : delete the episodes listed in REMOVE_IDS (and their covers) after the report.

Usage (from android-app/):
  python tools/review_content.py                 # report only, exit 1 if anything is flagged
  python tools/review_content.py --apply         # remove the reviewed ids, then re-run the report

The script never edits text; it only removes whole episodes that a human has already decided on.
Add new patterns to PATTERNS as they are discovered — every new content batch must pass with 0
findings before it is merged.
"""
import argparse
import json
import os
import re
import sys
from urllib.parse import urlparse

HERE = os.path.dirname(os.path.abspath(__file__))
APP = os.path.join(HERE, "..")
CONTENT = os.path.join(APP, "app", "src", "main", "assets", "content", "episodes.json")
COVERS = os.path.join(APP, "app", "src", "main", "assets", "covers")

# Episodes removed by management decision (D3, 2026-12-04):
#   bulk-189: NYT "Still Processing" bonus with a racial slur in the title and a wrong source label (ted)
#   the rest : promotional / housekeeping episodes with no teaching value (sales, "welcome", "community update")
REMOVE_IDS = {
    "bulk-189",  # N-word title, NYT content labelled TED
    "bulk-063",  # BLACK FRIDAY SALE
    "bulk-101",  # Welcome to RealLife English!
    "bulk-185",  # A Message from Amber about her Paris podcast
    "bulk-188",  # AEE Bonus! Try Our New IELTS Energy Podcast
    "bulk-190",  # AEE Bonus 10 Million Downloads
    "bulk-191",  # AEE Bonus: Special Invitation! Discover Boston
    "bulk-192",  # #368 Bonus - 8 SECRETS ...
    "bulk-195",  # #366 (Bonus) - Which One is Correct
    "bulk-197",  # Culips Community Update – September 2025
    "bulk-198",  # Culips Community Update – October 2025
    "bulk-199",  # Bonus episode #136 – Onwards and upwards
}

PROFANITY = re.compile(
    r"\b(n-?word|nigg(er|a)|fuck|shit|bitch|cunt|asshole|bastard|dick|piss|whore|slut|"
    r"rape|murder|suicide|nazi|hitler|porn|cocaine|meth|weed)\b", re.I)
PROMO = re.compile(
    r"\b(black ?friday|cyber monday|sale|discount|coupon|sale\b|community update|welcome to|"
    r"a message from|special invitation|try our new|million downloads|onwards and upwards|"
    r"is back|subscribe|patreon|kickstarter|giveaway)\b", re.I)
SOURCE_HOSTS = {
    "espresso": {"espressoenglish.net", "espresso-english.kit.com", "espressoenglish.libsyn.com",
                 "espressoenglish.lpages.co", "www.espressoenglish.net"},
    "english-we-speak": {"bbc.co.uk", "www.bbc.co.uk"},
    "6min": {"bbc.co.uk", "www.bbc.co.uk"},
    "luke": {"traffic.libsyn.com", "sites.libsyn.com"},
    "reallife": {"reallifeeng.libsyn.com"},
    "all-ears": {"allearsenglish.com", "www.allearsenglish.com"},
    "culips": {"esl.culips.com"},
    "ted": {"ted.com", "www.ted.com"},
}


def host_of(url: str) -> str:
    try:
        h = urlparse(url).netloc.lower()
        return h[4:] if h.startswith("www.") else h
    except Exception:
        return "?"


def review(episode, removed_pending):
    eid = episode["id"]
    findings = []
    text_fields = [episode.get("title", ""), episode.get("titleFa", ""),
                   episode.get("descriptionFa", ""), episode.get("subtitle", "")]
    for field in text_fields:
        if PROFANITY.search(field):
            findings.append(("PROFANITY", field.strip()[:80]))
            break
    if PROMO.search(episode.get("title", "")):
        findings.append(("PROMO/META", episode["title"].strip()[:80]))
    src = episode.get("source", "")
    allowed = SOURCE_HOSTS.get(src)
    if allowed:
        h = host_of(episode.get("sourceUrl", ""))
        if h not in allowed and h != "?":
            findings.append(("SOURCE_MISMATCH", f"source={src} host={h}"))
    if eid in REMOVE_IDS and not removed_pending:
        findings.append(("REMOVE_PENDING", eid))
    return findings


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--apply", action="store_true", help="remove REMOVE_IDS and their covers")
    args = ap.parse_args()

    with open(CONTENT, encoding="utf-8") as f:
        episodes = json.load(f)
    before = len(episodes)

    findings = []
    for ep in episodes:
        for kind, detail in review(ep, removed_pending=False):
            findings.append((ep["id"], kind, detail))

    print(f"episodes: {before}")
    for eid, kind, detail in findings:
        print(f"  [{kind}] {eid}: {detail}")

    if args.apply:
        keep = [ep for ep in episodes if ep["id"] not in REMOVE_IDS]
        removed = before - len(keep)
        with open(CONTENT, "w", encoding="utf-8") as f:
            json.dump(keep, f, ensure_ascii=False, separators=(",", ":"))
        covers_deleted = 0
        if os.path.isdir(COVERS):
            for eid in REMOVE_IDS:
                p = os.path.join(COVERS, f"{eid}.png")
                if os.path.exists(p):
                    os.remove(p)
                    covers_deleted += 1
        print(f"removed {removed} episodes and {covers_deleted} covers -> {len(keep)} remain")
        # Re-run the review on the new file; only non-REMOVE findings may remain.
        with open(CONTENT, encoding="utf-8") as f:
            episodes = json.load(f)
        remaining = [(ep["id"],) + x for ep in episodes for x in review(ep, removed_pending=True)]
        if remaining:
            print("STILL FLAGGED:")
            for r in remaining:
                print("  ", r)
            sys.exit(1)
        print("review clean: 0 findings")
    else:
        sys.exit(1 if findings else 0)


if __name__ == "__main__":
    main()
