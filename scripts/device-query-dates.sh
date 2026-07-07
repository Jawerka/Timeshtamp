#!/system/bin/sh
content query --uri content://media/external/images/media \
  --projection _id:_display_name:datetaken:date_modified \
  --where "relative_path LIKE 'DCIM/Timeshtamp/stamped/album_a8e125018140/%'" \
  > /sdcard/ts_media_dates.txt 2>&1
head -5 /sdcard/ts_media_dates.txt
