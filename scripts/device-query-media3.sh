#!/system/bin/sh
content query --uri content://media/external/images/media \
  --projection _id:_display_name:relative_path:date_modified \
  --where "relative_path LIKE 'DCIM/Timeshtamp/stamped/album_a8e125018140/%'" \
  > /sdcard/ts_media_stamped.txt 2>&1
echo STAMPED=$(grep -c Row /sdcard/ts_media_stamped.txt)
content query --uri content://media/external/images/media \
  --projection _id:_display_name:relative_path:date_modified \
  --where "relative_path LIKE 'DCIM/Timeshtamp/originals/album_a8e125018140/%'" \
  > /sdcard/ts_media_orig.txt 2>&1
echo ORIG=$(grep -c Row /sdcard/ts_media_orig.txt)
content query --uri content://media/external/images/media \
  --projection _id:_display_name:relative_path:date_modified \
  --where "relative_path='DCIM/Timeshtamp/stamped/' OR relative_path LIKE 'DCIM/Timeshtamp/stamped/%'" \
  > /sdcard/ts_media_stamped_all.txt 2>&1
grep "01.jpg" /sdcard/ts_media_stamped_all.txt | head -3
