#!/usr/bin/env python3
"""Re-verify all stamp times via OCR and fix DB mismatches."""
from __future__ import annotations

import importlib.util
import sqlite3
import subprocess
import sys
from datetime import datetime
from pathlib import Path

ADB = Path(r"C:\Users\Masny\AppData\Local\Android\Sdk\platform-tools\adb.exe")
REMOTE = "/sdcard/DCIM/Timeshtamp/stamped/album_a8e125018140"
ALBUM_ID = "a8e12501-8140-41f1-a6a6-447d887e8266"

spec = importlib.util.spec_from_file_location(
    "recover",
    Path(__file__).with_name("device-recover-stamp-times.py"),
)
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)


def adb(*args: str) -> subprocess.CompletedProcess[bytes]:
    return subprocess.run([str(ADB), *args], capture_output=True, check=True)


def main() -> None:
    work = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.cwd() / "stamp_verify"
    work.mkdir(parents=True, exist_ok=True)
    images = work / "images"
    images.mkdir(exist_ok=True)
    db_path = work / "timeshtamp.db"

    adb("shell", "am", "force-stop", "com.timeshtamp.app")
    proc = adb("exec-out", "run-as", "com.timeshtamp.app", "cat", "databases/timeshtamp.db")
    db_path.write_bytes(proc.stdout)

    import easyocr

    reader = easyocr.Reader(["en"], gpu=False, verbose=False)
    conn = sqlite3.connect(db_path)
    rows = conn.execute(
        "SELECT id, stampedRelativePath, appliedTimestampMs FROM photos WHERE albumId = ?",
        (ALBUM_ID,),
    ).fetchall()

    fixed = 0
    unchanged = 0
    failed: list[str] = []
    for photo_id, rel, db_ms in rows:
        name = rel.split("/")[-1]
        local = images / name
        if not local.exists():
            adb("pull", f"{REMOTE}/{name}", str(local))
        ocr_dt = mod.ocr_stamp_datetime(reader, local)
        if ocr_dt is None:
            failed.append(name)
            continue
        ocr_ms = int(ocr_dt.timestamp() * 1000)
        db_dt = datetime.fromtimestamp(db_ms / 1000)
        if abs(ocr_ms - db_ms) > 1000:
            conn.execute(
                "UPDATE photos SET appliedTimestampMs = ?, createdAtMs = ? WHERE id = ?",
                (ocr_ms, ocr_ms, photo_id),
            )
            conn.commit()
            fixed += 1
            print(f"FIX {name}: {db_dt.strftime('%d.%m.%Y %H:%M:%S')} -> {ocr_dt.strftime('%d.%m.%Y %H:%M:%S')}")
        else:
            unchanged += 1

    conn.close()
    print(f"FIXED={fixed} UNCHANGED={unchanged} FAILED={len(failed)}")
    if failed:
        print("FAILED:", ", ".join(failed))

    if fixed:
        adb("push", str(db_path), "/data/local/tmp/timeshtamp.db")
        adb("shell", "run-as", "com.timeshtamp.app", "cp", "/data/local/tmp/timeshtamp.db", "databases/timeshtamp.db")
        adb("shell", "run-as", "com.timeshtamp.app", "rm", "-f", "databases/timeshtamp.db-wal", "databases/timeshtamp.db-shm")
        adb("shell", "rm", "/data/local/tmp/timeshtamp.db")


if __name__ == "__main__":
    main()
