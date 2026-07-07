#!/system/bin/sh
ALBUM_SLUG="album_a8e125018140"
STAMP_SRC="/sdcard/DCIM/Timeshtamp/stamped"
ORIG_SRC="/sdcard/DCIM/Timeshtamp/originals/imported"
STAMP_DST="/sdcard/DCIM/Timeshtamp/stamped/${ALBUM_SLUG}"
ORIG_DST="/sdcard/DCIM/Timeshtamp/originals/${ALBUM_SLUG}"

mkdir -p "$STAMP_DST" "$ORIG_DST"

count_stamp=0
for f in "$STAMP_SRC"/*.jpg "$STAMP_SRC"/*.jpeg "$STAMP_SRC"/*.JPG; do
  [ -f "$f" ] || continue
  base=$(basename "$f")
  mv "$f" "$STAMP_DST/$base"
  count_stamp=$((count_stamp + 1))
done

count_orig=0
for f in "$ORIG_SRC"/orig_*; do
  [ -f "$f" ] || continue
  base=$(basename "$f")
  mv "$f" "$ORIG_DST/$base"
  count_orig=$((count_orig + 1))
done

echo "MOVED_STAMPED=$count_stamp"
echo "MOVED_ORIGINALS=$count_orig"
echo "STAMP_DST=$STAMP_DST"
echo "ORIG_DST=$ORIG_DST"
