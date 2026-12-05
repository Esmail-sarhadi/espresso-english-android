# -*- coding: utf-8 -*-
"""Builds content/conversations.json from conversations_data1..4.py (400 drills, A1-C2)."""

import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import conversations_data1
import conversations_data2
import conversations_data3
import conversations_data4

OUT = os.path.join(
    os.path.dirname(os.path.abspath(__file__)),
    "..",
    "app",
    "src",
    "main",
    "assets",
    "content",
    "conversations.json",
)


def build() -> list:
    drills = []
    for module in (conversations_data1, conversations_data2, conversations_data3, conversations_data4):
        for topic in module.DATA:
            for line_en, line_fa, reply_en, reply_fa, tip_fa in topic["exchanges"]:
                drills.append(
                    {
                        "id": "cv-%03d" % (len(drills) + 1),
                        "topic": topic["topic"],
                        "topicFa": topic["topicFa"],
                        "titleFa": topic["titleFa"],
                        "cefr": topic["cefr"],
                        "accent": topic.get("accent", "us"),
                        "settingFa": topic.get("settingFa", ""),
                        "line": line_en,
                        "lineFa": line_fa,
                        "reply": reply_en,
                        "replyFa": reply_fa,
                        "tipFa": tip_fa,
                    }
                )
    return drills


def main() -> None:
    drills = build()
    if len(drills) < 400:
        print("ERROR: only %d drills; 400 required" % len(drills))
        sys.exit(1)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(drills, f, ensure_ascii=False, indent=2)
    print("wrote %d drills to %s" % (len(drills), OUT))


if __name__ == "__main__":
    main()
