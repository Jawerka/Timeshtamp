#!/usr/bin/env python3
"""Rebuild photos table from MediaStore dump + album assignment."""
import re
import sqlite3
import sys
import uuid
from pathlib import Path

ALBUM_ID = "a8e12501-8140-41f1-a6a6-447d887e8266"
ALBUM_SLUG = "album_a8e125018140"
STAMP_PREFIX = f"DCIM/Timeshtamp/stamped/{ALBUM_SLUG}/"
ORIG_PREFIX = f"DCIM/Timeshtamp/originals/{ALBUM_SLUG}/"


def parse_content_dump(text: str) -> list[dict]:
    rows = []
    for line in text.splitlines():
        if "Row:" not in line:
            continue
        payload = re.sub(r"^\d+\s+", "", line.split("Row:", 1)[1].strip())
        row = {}
        for part in payload.split(","):
            part = part.strip()
            if "=" not in part:
                continue
            k, v = part.split("=", 1)
            row[k.strip()] = v.strip()
        if row:
            rows.append(row)
    return rows


def stamped_to_orig_name(stamped_name: str) -> str:
    return f"orig_{stamped_name}"


def full_relative_path(row: dict) -> str:
    rel = row.get("relative_path", "")
    name = row.get("_display_name") or row.get("display_name") or ""
    if not rel:
        return name
    if name and not rel.endswith(name):
        return rel.rstrip("/") + "/" + name
    return rel


def sequence_key(filename: str) -> str | None:
    m = re.match(r"(?:orig_)?(\d+)", filename)
    return m.group(1) if m else None


def modified_sec(row: dict, default: int) -> int:
    try:
        return int(row.get("date_modified", default) or default)
    except ValueError:
        return default


def find_orig_match(
    stamped_name: str,
    stamped_row: dict,
    by_rel: dict[str, dict],
    used_orig_rels: set[str],
    default_ts: int,
) -> tuple[str, dict] | None:
    exact = ORIG_PREFIX + stamped_to_orig_name(stamped_name)
    om = by_rel.get(exact)
    if om and exact not in used_orig_rels:
        return exact, om

    stamped_seq = sequence_key(stamped_name)
    stamped_ts = modified_sec(stamped_row, default_ts)
    candidates: list[tuple[int, str, dict]] = []
    for rel, row in by_rel.items():
        if not rel.startswith(ORIG_PREFIX) or rel in used_orig_rels:
            continue
        if stamped_seq and sequence_key(row.get("_display_name", "")) != stamped_seq:
            continue
        candidates.append((abs(modified_sec(row, default_ts) - stamped_ts), rel, row))
    if not candidates:
        return None
    candidates.sort(key=lambda item: item[0])
    _, rel, row = candidates[0]
    return rel, row


def main(db_path: Path, *media_dumps: Path) -> None:
    media: list[dict] = []
    for dump in media_dumps:
        media.extend(parse_content_dump(dump.read_text(encoding="utf-8", errors="replace")))
    by_rel: dict[str, dict] = {}
    for m in media:
        rel = full_relative_path(m)
        if rel:
            by_rel[rel] = m

    stamped = {
        rel: m for rel, m in by_rel.items()
        if rel.startswith(STAMP_PREFIX)
    }

    conn = sqlite3.connect(db_path)
    conn.execute("DELETE FROM photos")
    inserted = 0
    now = 1783437000000
    used_orig_rels: set[str] = set()

    for rel, sm in sorted(stamped.items(), key=lambda item: modified_sec(item[1], now)):
        name = sm.get("_display_name") or sm.get("display_name") or rel.split("/")[-1]
        match = find_orig_match(name, sm, by_rel, used_orig_rels, now)
        if not match:
            continue
        orig_rel, om = match
        used_orig_rels.add(orig_rel)
        sid = sm.get("_id", "0")
        oid = om.get("_id", "0")
        applied_ms = modified_sec(sm, now) * 1000
        conn.execute(
            """
            INSERT INTO photos (
                id, originalRelativePath, stampedRelativePath,
                originalContentUri, stampedContentUri,
                appliedTimestampMs, source, createdAtMs,
                stampAppearance, capturedAtMs, albumId
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                str(uuid.uuid4()),
                orig_rel,
                rel,
                f"content://media/external/images/media/{oid}",
                f"content://media/external/images/media/{sid}",
                applied_ms,
                "IMPORT",
                now,
                None,
                None,
                ALBUM_ID,
            ),
        )
        inserted += 1

    conn.commit()
    conn.close()
    print(f"INSERTED={inserted}")


if __name__ == "__main__":
    main(Path(sys.argv[1]), *[Path(p) for p in sys.argv[2:]])
