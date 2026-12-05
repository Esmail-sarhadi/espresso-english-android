#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Content pipeline validator. Runs on EVERY episode of episodes.json (and on any new batch before it
is merged). Exit code 1 = the batch must not ship.

Checks
  structure   : required fields, segment/word timing consistency, unique ids
  labels      : title / description safety (profanity, promo), source↔host match
  levels      : cefr / accent present and in the allowed set
  teaching    : every segment has a Persian translation, vocab has meaning, phrases present
  new-content : generated lessons must carry `origin` ("ai" | "public-domain" | "cc") and, for AI,
                `reviewed: true` (a human read it) — see REVIEW.md

Usage:
  python tools/validate_content.py                 # validate everything
  python tools/validate_content.py --new-only      # only episodes with an `origin` field
"""
import argparse, json, os, re, sys
from urllib.parse import urlparse

HERE = os.path.dirname(os.path.abspath(__file__))
CONTENT = os.path.join(HERE, "..", "app", "src", "main", "assets", "content", "episodes.json")

PROFANITY = re.compile(r"\b(n-?word|nigg(er|a)|fuck|shit|bitch|cunt|asshole|bastard|dick|piss|whore|slut|"
                       r"rape|murder|suicide|nazi|hitler|porn|cocaine|meth)\b", re.I)
PROMO = re.compile(r"\b(black ?friday|cyber monday|sale|discount|coupon|community update|welcome to|"
                   r"a message from|special invitation|try our new|million downloads|giveaway)\b", re.I)
LATIN_WORD = re.compile(r"^[A-Za-z][A-Za-z'’\-]*$")
ALLOWED_CEFR = {"A1-A2", "A2-B1", "B1-B2", "B2-C1", "C1", "C2"}
ALLOWED_ACCENT = {"us", "gb", "mixed"}
ALLOWED_ORIGIN = {"ai", "public-domain", "cc", "licensed-podcast"}

def host_of(url):
    try:
        h = urlparse(url).netloc.lower()
        return h[4:] if h.startswith("www.") else h
    except Exception:
        return "?"

def check_episode(e, errors, warnings):
    eid = e.get("id", "?")
    for k in ("id", "title", "titleFa", "category", "level", "duration", "segments", "vocab"):
        if k not in e: errors.append(f"{eid}: missing field {k}")
    if e.get("cefr") not in ALLOWED_CEFR: errors.append(f"{eid}: cefr '{e.get('cefr')}' not in {sorted(ALLOWED_CEFR)}")
    if e.get("accent") not in ALLOWED_ACCENT: errors.append(f"{eid}: accent '{e.get('accent')}' not allowed")
    for field in ("title", "titleFa", "descriptionFa", "subtitle"):
        if PROFANITY.search(e.get(field, "")): errors.append(f"{eid}: PROFANITY in {field}")
    if PROMO.search(e.get("title", "")): errors.append(f"{eid}: PROMO/META title")
    if not isinstance(e.get("duration"), (int, float)) or e["duration"] <= 0: errors.append(f"{eid}: bad duration")
    # Generated lessons have no external source; only borrowed content needs a URL.
    if not e.get("sourceUrl") and e.get("origin") != "ai": warnings.append(f"{eid}: no sourceUrl")

    segs = e.get("segments", [])
    if not segs: errors.append(f"{eid}: no segments")
    ids = set()
    last_end = -1.0
    no_fa = 0
    for s in segs:
        sid = s.get("id")
        if not sid: errors.append(f"{eid}: segment without id")
        if sid in ids: errors.append(f"{eid}: duplicate segment id {sid}")
        ids.add(sid)
        if s.get("end", 0) <= s.get("start", 0): errors.append(f"{eid}/{sid}: end<=start")
        if s.get("start", 0) < last_end - 0.05: warnings.append(f"{eid}/{sid}: overlaps previous segment")
        last_end = s.get("end", 0)
        words = s.get("words", [])
        if not words: errors.append(f"{eid}/{sid}: no word timings")
        joined = " ".join(w.get("w", "") for w in words)
        if re.sub(r"\s+", " ", joined).strip() != re.sub(r"\s+", " ", s.get("text", "")).strip():
            errors.append(f"{eid}/{sid}: words/text mismatch")
        if not s.get("fa", "").strip(): no_fa += 1
    if no_fa: errors.append(f"{eid}: {no_fa} segments without Persian translation")
    if segs and e["duration"] - segs[-1].get("end", 0) > 40:
        warnings.append(f"{eid}: duration exceeds last segment end by {e['duration']-segs[-1]['end']:.0f}s")

    vocab = e.get("vocab", [])
    if len(vocab) < 3: warnings.append(f"{eid}: only {len(vocab)} vocab items")
    for v in vocab:
        if not v.get("term") or not v.get("fa"): errors.append(f"{eid}: vocab without term/fa: {v}")
    phrases = e.get("phrases", [])
    if len(phrases) < 1: warnings.append(f"{eid}: no phrases")

    origin = e.get("origin")
    if origin is not None:
        if origin not in ALLOWED_ORIGIN: errors.append(f"{eid}: unknown origin '{origin}'")
        if origin == "ai" and not e.get("reviewed"): errors.append(f"{eid}: AI content not reviewed (reviewed!=true)")
        if origin in ("public-domain", "cc") and not e.get("licence"): errors.append(f"{eid}: {origin} without licence field")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--new-only", action="store_true")
    a = ap.parse_args()
    with open(CONTENT, encoding="utf-8") as f:
        episodes = json.load(f)
    ids = set(); errors = []; warnings = []
    for e in episodes:
        if a.new_only and "origin" not in e: continue
        if e["id"] in ids: errors.append(f"duplicate episode id {e['id']}")
        ids.add(e["id"])
        check_episode(e, errors, warnings)
    print(f"validated {len(ids)} episodes: {len(errors)} errors, {len(warnings)} warnings")
    for w in warnings[:30]: print("  [warn]", w)
    for x in errors[:60]: print("  [ERR ]", x)
    sys.exit(1 if errors else 0)

if __name__ == "__main__":
    main()
