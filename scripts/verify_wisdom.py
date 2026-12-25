#!/usr/bin/env python3
"""Compare the 11 seed cards with locally reviewed excerpts, without network access.

Usage: python3 verify_wisdom.py [wisdom.json] [wisdom-sources.json] [--self-test]

Only whitespace from printed line wraps was folded when capturing these excerpts.
Source text excludes editorial ellipses. Human review against the linked edition
is required before changing a source fixture. Never regenerate fixtures from cards.
This is a transcription check. Meaning and interpretation need separate review.
"""

import argparse
import json
from pathlib import Path
from urllib.parse import urlsplit

HERE = Path(__file__).resolve().parent
FIELDS = {
    "name",
    "art",
    "tradition",
    "line",
    "reference",
    "translator",
    "year",
    "sourceUrl",
    "explanation",
}
# Book, art key, rotation group, publication year, marked omissions.
CARDS = (
    ("Rig Veda", "river", "Hindu", 1897, "", ""),
    ("Upanishads", "door", "Hindu", 1904, "", "…"),
    ("Greek", "moon", "Greek philosophy", 1877, "", "…"),
    ("Sikh", "pool", "Sikh", 1909, "…", ""),
    ("Bhagavad Gita", "lamp", "Hindu", 1909, "", ""),
    ("Quran", "star", "Muslim", 1880, "", ""),
    ("Bible", "tree", "Christian", 2020, "", ""),
    ("Avesta", "fire", "Zoroastrian", 1887, "", "…"),
    ("Jain", "web", "Jain", 1920, "", ""),
    ("Buddhist", "lotus", "Buddhist", 1881, "…", ""),
    ("Jewish", "dawn", "Jewish", 1917, "…", ""),
)


def require(condition, detail):
    if not condition:
        raise ValueError(detail)


def unique_object(pairs):
    obj = dict(pairs)
    require(len(pairs) == len(obj), "Duplicate JSON key")
    return obj


def read(path):
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_object)


def text(value):
    return isinstance(value, str) and bool(value) and value == value.strip()


def verify(cards, sources):
    require(
        isinstance(cards, list) and len(cards) == len(CARDS), "Expected 11 seed cards"
    )
    require(
        isinstance(sources, dict) and set(sources) == {row[0] for row in CARDS},
        "Expected the reviewed source for each seed card",
    )
    for card, (name, art, tradition, year, prefix, suffix) in zip(cards, CARDS):
        source = sources[name]
        require(
            isinstance(source, dict)
            and set(source) == {"sourceUrl", "excerpt"}
            and all(text(v) for v in source.values())
            and "…" not in source["excerpt"],
            f"{name} has a malformed source fixture",
        )
        url = urlsplit(source["sourceUrl"])
        require(
            url.scheme == "https"
            and url.hostname
            and not url.username
            and not url.password,
            f"{name} requires a public HTTPS source",
        )
        require(
            isinstance(card, dict)
            and set(card) == FIELDS
            and all(text(card[k]) for k in FIELDS - {"year"}),
            f"{name} has invalid card fields",
        )
        require(
            (card["name"], card["art"], card["tradition"]) == (name, art, tradition),
            f"Expected {name}, {art}, {tradition} in preview order",
        )
        require(
            type(card["year"]) is int and card["year"] == year,
            f"{name} edition changed",
        )
        require(card["sourceUrl"] == source["sourceUrl"], f"{name} source link changed")
        # No trimming, case folding, Unicode normalization, or punctuation repair.
        require(
            card["line"] == prefix + source["excerpt"] + suffix,
            f"{name} excerpt or omission mark changed",
        )
        paragraphs = card["explanation"].split("\n\n")
        require(
            len(paragraphs) > 1
            and all(text(p) and p.isprintable() and "|" not in p for p in paragraphs),
            f"{name} needs plain explanation paragraphs separated by two line breaks",
        )


def self_test(cards, sources):
    count = 0
    for index, card in enumerate(cards):
        mutations = {
            "line": card["line"].swapcase(),
            "sourceUrl": card["sourceUrl"] + "#changed",
            "tradition": "unknown",
            "year": str(card["year"]),
            "explanation": card["explanation"].replace("\n\n", "|"),
        }
        checks = list(mutations.items())
        if "…" in card["line"]:
            checks.append(("line", card["line"].strip("…")))
        if card["name"] == "Upanishads":
            checks.append(("line", card["line"].replace("\n", " ")))
        if card["name"] == "Bhagavad Gita":
            checks.append(("line", card["line"].replace("flicker,”", "flicker”")))
        if card["name"] == "Jain":
            checks.append(("line", card["line"].replace("i.e ,", "i.e.,")))
        for key, value in checks:
            trial = cards.copy()
            trial[index] = dict(card, **{key: value})
            try:
                verify(trial, sources)
            except ValueError:
                count += 1
                continue
            raise ValueError(f"Mutation passed for {card['name']} {key}")
    print(f"Rejected {count} altered seed cards.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "cards",
        nargs="?",
        type=Path,
        default=HERE.parent / "app/src/main/assets/wisdom.json",
    )
    parser.add_argument(
        "sources",
        nargs="?",
        type=Path,
        default=HERE.parent / "qa/editorial/wisdom-sources.json",
    )
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    try:
        cards, sources = read(args.cards), read(args.sources)
        verify(cards, sources)
        print("11 excerpts match their reviewed sources across 9 traditions.")
        if args.self_test:
            self_test(cards, sources)
    except (OSError, ValueError) as err:
        parser.exit(1, f"Wisdom validation failed. {err}\n")


if __name__ == "__main__":
    main()
