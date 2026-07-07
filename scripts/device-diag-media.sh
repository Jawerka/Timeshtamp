#!/system/bin/sh
content query --uri content://media/external/images/media/32825 --projection _id:_display_name:relative_path:is_pending > /sdcard/ts_q1.txt 2>&1
content query --uri content://media/external/images/media/32825 --projection _id:_data:relative_path > /sdcard/ts_q1b.txt 2>&1
ls -la /sdcard/DCIM/Timeshtamp/stamped/album_a8e125018140/01.jpg > /sdcard/ts_ls.txt 2>&1
wc -c /sdcard/DCIM/Timeshtamp/stamped/album_a8e125018140/01.jpg >> /sdcard/ts_ls.txt 2>&1
