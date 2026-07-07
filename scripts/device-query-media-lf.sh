#!/system/bin/sh
content query --uri content://media/external/images/media \
  --projection _id:display_name:relative_path:date_modified \
  --where "relative_path LIKE 'DCIM/Timeshtamp/stamped/%'" > /sdcard/ts_media_stamped.txt 2>&1
echo STAMPED_LINES=$(grep -c Row /sdcard/ts_media_stamped.txt)
content query --uri content://media/external/images/media \
  --projection _id:display_name:relative_path:date_modified \
  --where "relative_path LIKE 'DCIM/Timeshtamp/originals/%'" > /sdcard/ts_media_orig.txt 2>&1
echo ORIG_LINES=$(grep -c Row /sdcard/ts_media_orig.txt)
