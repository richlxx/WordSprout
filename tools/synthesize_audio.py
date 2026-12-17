#!/usr/bin/env python3
"""预生成单词与对话的发音：edge-tts (en-GB-LibbyNeural) -> assets/audio/<md5>.mp3

用法（项目根目录）:
  uv venv .tools/tts/.venv
  uv pip install --python .tools/tts/.venv/Scripts/python.exe edge-tts
  .tools/tts/.venv/Scripts/python.exe tools/synthesize_audio.py
"""
import asyncio
import hashlib
import json
import os
import sys
from pathlib import Path

import edge_tts

ROOT = Path(__file__).resolve().parents[1]
WORDS = ROOT / "app/src/main/assets/words.json"
SENTENCES = ROOT / "app/src/main/assets/sentences.json"
OUT = ROOT / "app/src/main/assets/audio"
PARTS = ROOT / ".tools/tts/parts"
MANIFEST = ROOT / ".tools/tts/audio_manifest.json"
VOICE = "en-GB-LibbyNeural"
CONCURRENCY = 5
RETRIES = 4


def normalize(text: str) -> str:
    return " ".join(text.strip().lower().split())


def key_of(text: str) -> str:
    return hashlib.md5(normalize(text).encode("utf-8")).hexdigest()


def clean_token(raw: str) -> str:
    start, end = 0, len(raw)
    while start < end and not (raw[start].isalnum() or raw[start] == "'"):
        start += 1
    while end > start and not (raw[end - 1].isalnum() or raw[end - 1] == "'"):
        end -= 1
    return raw[start:end].strip("'") or raw


def collect_texts() -> list:
    data = json.loads(WORDS.read_text(encoding="utf-8"))
    texts = [w["w"] for book in data["books"] for w in book["words"]]
    if SENTENCES.exists():
        sentences = json.loads(SENTENCES.read_text(encoding="utf-8"))
        for book in sentences["books"]:
            for module in book["modules"]:
                for item in module["lines"]:
                    en = item["en"]
                    texts.append(en)
                    texts.extend(clean_token(tok) for tok in en.split())
    return texts


def utterance(text: str) -> str:
    sentence = text.strip()
    if not sentence:
        return sentence
    sentence = sentence[0].upper() + sentence[1:]
    if sentence[-1] not in ".!?…":
        sentence += "."
    return sentence


async def synthesize(sem, text, stats):
    dst = OUT / f"{key_of(text)}.mp3"
    if dst.exists() and dst.stat().st_size > 2000:
        stats["skip"] += 1
        return
    async with sem:
        for attempt in range(1, RETRIES + 1):
            try:
                part = PARTS / f"{key_of(text)}.part"
                PARTS.mkdir(parents=True, exist_ok=True)
                with open(part, "wb") as f:
                    async for chunk in edge_tts.Communicate(utterance(text), VOICE).stream():
                        if chunk["type"] == "audio":
                            f.write(chunk["data"])
                if part.stat().st_size > 2000:
                    os.replace(part, dst)
                    stats["done"] += 1
                else:
                    raise RuntimeError("empty audio")
                if (stats["done"] + stats["skip"]) % 25 == 0:
                    print(f'progress {stats["done"] + stats["skip"]}/{stats["total"]}', flush=True)
                return
            except Exception as exc:
                try:
                    part.unlink(missing_ok=True)
                except OSError:
                    pass
                if attempt == RETRIES:
                    stats["failed"].append(text)
                    print(f"FAIL {text}: {exc}", flush=True)
                else:
                    await asyncio.sleep(1.5 * attempt)


async def main():
    texts = collect_texts()
    uniques = sorted(set(texts), key=lambda t: normalize(t))
    OUT.mkdir(parents=True, exist_ok=True)
    print(f"texts={len(texts)} unique={len(uniques)} voice={VOICE}", flush=True)

    manifest = {}
    for text in uniques:
        manifest[key_of(text)] = text
    MANIFEST.parent.mkdir(parents=True, exist_ok=True)
    MANIFEST.write_text(json.dumps(manifest, ensure_ascii=False, indent=1), encoding="utf-8")

    sem = asyncio.Semaphore(CONCURRENCY)
    stats = {"done": 0, "skip": 0, "failed": [], "total": len(uniques)}
    await asyncio.gather(*(synthesize(sem, t, stats) for t in uniques))

    if stats["failed"]:
        print("failed texts:", stats["failed"], flush=True)
        sys.exit(1)

    needed = {f"{key_of(t)}.mp3" for t in uniques}
    removed = 0
    for f in OUT.glob("*.mp3"):
        if f.name not in needed:
            f.unlink()
            removed += 1
    files = list(OUT.glob("*.mp3"))
    size = sum(f.stat().st_size for f in files)
    print(
        f"finished done={stats['done']} skip={stats['skip']} failed=0 "
        f"files={len(files)} removed={removed} size={size/1024/1024:.1f}MB",
        flush=True,
    )


if __name__ == "__main__":
    asyncio.run(main())
