#!/usr/bin/env python3
"""Recover appliedTimestampMs from burned-in stamp text (memory-safe batch)."""
from __future__ import annotations

import gc
import re
import sqlite3
import subprocess
import sys
from datetime import datetime
from pathlib import Path

import easyocr
from PIL import Image

ALBUM_ID = "a8e12501-8140-41f1-a6a6-447d887e8266"
REMOTE_DIR = "/sdcard/DCIM/Timeshtamp/stamped/album_a8e125018140"
ADB = Path(r"C:\Users\Masny\AppData\Local\Android\Sdk\platform-tools\adb.exe")

STAMP_RE = re.compile(
    r"(\d{2})\.(\d{2})\.(\d{4})\s+(\d{2})[.:](\d{2})[.:](\d{2})"
)


def expand_merged_time(rest: str) -> str | None:
    if len(rest) == 6:
        return rest
    if len(rest) == 5:
        for prefix in ("1", "0"):
            candidate = prefix + rest
            h, mi, s = int(candidate[0:2]), int(candidate[2:4]), int(candidate[4:6])
            if 0 <= h <= 23 and 0 <= mi <= 59 and 0 <= s <= 59:
                return candidate
    return None


def normalize_ocr_text(text: str) -> str:
    text = text.replace("\n", " ").strip()
    text = text.replace(",", ".").replace("/", ".")
    text = re.sub(r"(\d{2})1(\d{2})\.(\d{4})", r"\1.\2.\3", text)
    compact = text.replace(" ", "")
    merged = re.match(r"^(\d{2})\.(\d{2})\.(\d{4})(\d{5,6})$", compact)
    if merged:
        d, month, y, rest = merged.groups()
        expanded = expand_merged_time(rest)
        if expanded:
            return f"{d}.{month}.{y} {expanded[0:2]}:{expanded[2:4]}:{expanded[4:6]}"
    noisy = re.match(r"^(\d{2})\.(\d{2})\.(\d{4})\d(\d{2})\.(\d{2})\.(\d{2})$", compact)
    if noisy:
        d, month, y, h, mi, s = noisy.groups()
        return f"{d}.{month}.{y} {h}:{mi}:{s}"
    return text


def correct_contextual_month(dt: datetime) -> datetime:
    # OCR / stamp font sometimes yields 06.12 instead of 06.07 in a July batch.
    if dt.year == 2026 and dt.day == 6 and dt.month == 12:
        return dt.replace(month=7)
    return dt


def parse_stamp(text: str) -> datetime | None:
    text = normalize_ocr_text(text)
    m = STAMP_RE.search(text)
    if not m:
        return None
    d, month, y, h, mi, s = map(int, m.groups())
    if not (1 <= month <= 12 and 1 <= d <= 31 and 0 <= h <= 23 and 0 <= mi <= 59 and 0 <= s <= 59):
        return None
    try:
        return correct_contextual_month(datetime(y, month, d, h, mi, s))
    except ValueError:
        return None


def crop_boxes(width: int, height: int) -> list[tuple[int, int, int, int]]:
    return [
        (int(width * 0.48), int(height * 0.84), width, height),
        (0, int(height * 0.88), width, height),
        (int(width * 0.15), int(height * 0.86), width, height),
        (int(width * 0.40), int(height * 0.82), width, height),
    ]


def ocr_stamp_datetime(reader: easyocr.Reader, path: Path) -> datetime | None:
    img = Image.open(path)
    w, h = img.size
    for box in crop_boxes(w, h):
        crop = img.crop(box)
        if crop.width < 40 or crop.height < 12:
            continue
        scale = 4 if crop.width < 250 else 2
        up = crop.resize((crop.width * scale, crop.height * scale), Image.Resampling.LANCZOS)
        tmp = path.with_name(path.stem + ".ocr.jpg")
        up.save(tmp, quality=85)
        try:
            lines = reader.readtext(
                str(tmp),
                detail=0,
                canvas_size=1280,
                mag_ratio=1.0,
                paragraph=False,
            )
        except Exception as ex:
            print(f"  OCR error: {ex}")
            lines = []
        finally:
            tmp.unlink(missing_ok=True)
        for line in lines:
            dt = parse_stamp(line)
            if dt:
                return dt
    return None


def adb(*args: str, check: bool = True) -> subprocess.CompletedProcess[bytes]:
    return subprocess.run([str(ADB), *args], capture_output=True, check=check)


def pull_db(dest: Path) -> None:
    adb("shell", "am", "force-stop", "com.timeshtamp.app")
    proc = adb("exec-out", "run-as", "com.timeshtamp.app", "cat", "databases/timeshtamp.db")
    dest.write_bytes(proc.stdout)


def push_db(src: Path) -> None:
    adb("push", str(src), "/data/local/tmp/timeshtamp.db")
    adb("shell", "run-as", "com.timeshtamp.app", "cp", "/data/local/tmp/timeshtamp.db", "databases/timeshtamp.db")
    adb("shell", "run-as", "com.timeshtamp.app", "rm", "-f", "databases/timeshtamp.db-wal", "databases/timeshtamp.db-shm")
    adb("shell", "rm", "/data/local/tmp/timeshtamp.db")


def main() -> None:
    work = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.cwd() / "stamp_migrate"
    work.mkdir(parents=True, exist_ok=True)
    images_dir = work / "images"
    images_dir.mkdir(exist_ok=True)
    db_path = work / "timeshtamp.db"

    if not ADB.exists():
        raise SystemExit(f"adb not found: {ADB}")

    print("Loading OCR model...")
    reader = easyocr.Reader(["en"], gpu=False, verbose=False)

    pull_db(db_path)
    conn = sqlite3.connect(db_path)
    rows = conn.execute(
        "SELECT id, stampedRelativePath FROM photos WHERE albumId = ? ORDER BY stampedRelativePath",
        (ALBUM_ID,),
    ).fetchall()

    updated = 0
    failed: list[str] = []
    for i, (photo_id, rel_path) in enumerate(rows, start=1):
        name = rel_path.split("/")[-1]
        local = images_dir / name
        if not local.exists():
            print(f"[{i}/{len(rows)}] pull {name}")
            adb("pull", f"{REMOTE_DIR}/{name}", str(local))
        else:
            print(f"[{i}/{len(rows)}] ocr {name}")
        dt = ocr_stamp_datetime(reader, local)
        if not dt:
            failed.append(name)
            print(f"  FAIL {name}")
        else:
            ms = int(dt.timestamp() * 1000)
            conn.execute(
                "UPDATE photos SET appliedTimestampMs = ?, createdAtMs = ? WHERE id = ?",
                (ms, ms, photo_id),
            )
            conn.commit()
            updated += 1
            print(f"  OK -> {dt.strftime('%d.%m.%Y %H:%M:%S')}")
        if i % 5 == 0:
            gc.collect()

    conn.close()
    print(f"UPDATED={updated} FAILED={len(failed)}")
    if failed:
        print("FAILED:", ", ".join(failed))
    if updated:
        push_db(db_path)
        adb("shell", "monkey", "-p", "com.timeshtamp.app", "-c", "android.intent.category.LAUNCHER", "1", check=False)


if __name__ == "__main__":
    main()
