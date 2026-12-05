# -*- coding: utf-8 -*-
"""Bulk micro-lesson generator: turns compact authored lessons into episodes.json records.

Each authored lesson is a dict:
  id, title, titleFa, cefr, accent, cat, desc, tags, topics,
  paras: [(en, fa), ...]   # 2 short paragraphs
  vocab: [(term, fa, pos, ipa), ...]
  phrases: [(en, fa, note), ...]

Reuses build_lesson.build for sentence splitting / proportional TTS timings.
Run:  python _bulk_gen.py            (appends all packs, skips existing ids)
"""
import json, os, sys, importlib

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import build_lesson

CONTENT = os.path.join(HERE, "..", "android-app", "app", "src", "main", "assets", "content", "episodes.json")

PACKS = ["_bulk_p1", "_bulk_p2", "_bulk_p3", "_bulk_p4", "_bulk_p5", "_bulk_p6", "_bulk_p7", "_bulk_p8"]


def to_source(L):
    return {
        "id": L["id"], "title": L["title"], "titleFa": L["titleFa"],
        "subtitle": L.get("subtitle", "درس کوتاه"),
        "cefr": L["cefr"], "accent": L.get("accent", "us"),
        "category": L.get("cat", "listening"), "origin": "ai", "reviewed": True,
        "sourceUrl": "", "descriptionFa": L["desc"],
        "tags": L.get("tags", ["درس کوتاه"]), "topics": L.get("topics", ["daily"]),
        "paragraphs": [{"en": en, "fa": fa} for en, fa in L["paras"]],
        "vocab": [{"term": t, "fa": f, "pos": p, "ipa": i, "en": "", "example": ""} for t, f, p, i in L["vocab"]],
        "phrases": [{"en": e, "fa": f, "note": n} for e, f, n in L["phrases"]],
    }


def main():
    episodes = json.load(open(CONTENT, encoding="utf-8"))
    existing = {e["id"] for e in episodes}
    added = 0
    for pack in PACKS:
        try:
            mod = importlib.import_module(pack)
        except ModuleNotFoundError:
            continue
        for L in mod.LESSONS:
            if L["id"] in existing:
                continue
            ep = build_lesson.build(to_source(L))
            episodes.append(ep)
            existing.add(L["id"])
            added += 1
    json.dump(episodes, open(CONTENT, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(f"added {added} lessons -> {len(episodes)} total")


if __name__ == "__main__":
    main()
