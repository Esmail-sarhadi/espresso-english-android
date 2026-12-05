#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Turn a hand-written lesson source (JSON) into a complete episode record and append it to
episodes.json. Used by content-pipeline/ for AI-generated and public-domain lessons.

Source format (content-pipeline/src/<id>.json):
{
  "id": "story-001", "title": "...", "titleFa": "...", "cefr": "A2-B1", "accent": "us"|"gb",
  "category": "vocabulary"|"conversation"|"listening"|..., "origin": "ai"|"public-domain"|"cc",
  "licence": "(required for public-domain/cc)", "reviewed": true,
  "sourceUrl": "", "descriptionFa": "...", "tags": ["..."],
  "paragraphs": [ {"en": "...", "fa": "..."} , ... ],        # each becomes one or more segments
  "vocab": [ {"term","fa","pos","en","example","ipa"} ],     # >= 3
  "phrases": [ {"en","fa","note"} ],                         # >= 1
  "topics": ["travel", ...]
}

Timing: sentences are split from paragraphs and given proportional word timings; the whole lesson
is normalised to a natural speaking rate (~150 wpm) so the TTS and the transcript line up.
"""
import argparse, json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "android-app")
CONTENT = os.path.join(ROOT, "app", "src", "main", "assets", "content", "episodes.json")

WPM = 150.0          # words per minute for a medium TTS voice
PAUSE_SENTENCE = 0.35
PAUSE_PARAGRAPH = 0.9
PEAKS = 110

def split_sentences(text):
    parts = re.split(r"(?<=[.!?…])\s+(?=[\"'“‘A-Z])", text.strip())
    return [p.strip() for p in parts if p.strip()]

def level_score(text):
    """Rough CEFR sanity check: mean sentence length and mean word length."""
    sents = [s for s in re.split(r"(?<=[.!?])\s+", text) if s.strip()]
    words = re.findall(r"[A-Za-z']+", text)
    if not sents or not words: return 0, 0
    return len(words) / len(sents), sum(len(w) for w in words) / len(words)

def build(src):
    eid = src["id"]
    segs = []
    t = 0.0
    for pi, para in enumerate(src["paragraphs"]):
        en, fa = para["en"].strip(), para["fa"].strip()
        # Persian lines per sentence when the source gives a list, else one line for the paragraph.
        fa_sents = [x.strip() for x in re.split(r"(?<=[.!؟…])\s+", fa) if x.strip()] if len(fa) > 0 else []
        sents = split_sentences(en)
        # map fa sentence i to en sentence i when counts match, otherwise repeat the paragraph fa
        for si, s in enumerate(sents):
            words = s.split()
            dur = max(0.6, len(words) / WPM * 60.0)
            start = t
            t += dur
            ws = []
            cursor = start
            total_chars = sum(max(1, len(w)) for w in words) or 1
            for w in words:
                share = max(1, len(w)) / total_chars * dur
                ws.append({"w": w, "s": round(cursor, 2), "e": round(cursor + share, 2)})
                cursor += share
            seg_fa = fa_sents[si] if (len(fa_sents) == len(sents) and si < len(fa_sents)) else (fa if si == 0 else "")
            segs.append({"id": f"{eid}-{len(segs)+1}", "start": round(start, 2), "end": round(start + dur, 2),
                         "text": s, "words": ws, "fa": seg_fa})
            t += PAUSE_SENTENCE
        t += PAUSE_PARAGRAPH
    duration = round(t, 2)
    ep = {
        "id": eid,
        "title": src["title"],
        "titleFa": src["titleFa"],
        "subtitle": src.get("subtitle", "داستان کوتاه"),
        "category": src.get("category", "listening"),
        "level": {"A1-A2": "beginner", "A2-B1": "beginner", "B1-B2": "intermediate", "B2-C1": "upper", "C1": "advanced", "C2": "advanced"}[src["cefr"]],
        "duration": duration,
        "audio": "",
        "peaks": [40] * PEAKS,
        "descriptionFa": src["descriptionFa"],
        "tags": src.get("tags", []),
        "source": "espresso-generated",
        "sourceUrl": src.get("sourceUrl", ""),
        "ttsOnly": True,
        "cefr": src["cefr"],
        "accent": src.get("accent", "us"),
        "origin": src["origin"],
        "reviewed": bool(src.get("reviewed", False)),
        "topics": src.get("topics", []),
        "segments": segs,
        "vocab": [dict(v, ipa=v.get("ipa", ""), pos=v.get("pos", ""), en=v.get("en", ""), example=v.get("example", "")) for v in src["vocab"]],
        "phrases": [dict(p, note=p.get("note", "")) for p in src["phrases"]],
    }
    if "licence" in src: ep["licence"] = src["licence"]
    return ep

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("src", nargs="+", help="source json files")
    ap.add_argument("--dry", action="store_true")
    a = ap.parse_args()
    with open(CONTENT, encoding="utf-8") as f:
        episodes = json.load(f)
    existing = {e["id"] for e in episodes}
    added = 0
    for path in a.src:
        src = json.load(open(path, encoding="utf-8"))
        if src["id"] in existing:
            print(f"skip {src['id']} (exists)"); continue
        ep = build(src)
        full = " ".join(s["text"] for s in ep["segments"])
        msl, mwl = level_score(full)
        print(f"{ep['id']}: {len(ep['segments'])} segs, {ep['duration']}s, mean sentence {msl:.1f} words, mean word {mwl:.1f} chars, {ep['cefr']}")
        episodes.append(ep); existing.add(ep["id"]); added += 1
    if a.dry or added == 0:
        print("dry run / nothing added"); return
    with open(CONTENT, "w", encoding="utf-8") as f:
        json.dump(episodes, f, ensure_ascii=False, separators=(",", ":"))
    print(f"added {added} episodes -> {len(episodes)} total")

if __name__ == "__main__":
    main()
