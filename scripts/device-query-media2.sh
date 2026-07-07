#!/system/bin/sh
content query --uri content://media/external/images/media --projection _id:_display_name:relative_path --where "relative_path LIKE '%Timeshtamp%'" > /sdcard/ts_qts.txt 2>&1
echo ERR=$(head -1 /sdcard/ts_qts.txt)
echo ROWS=$(grep -c Row /sdcard/ts_qts.txt)
grep Row /sdcard/ts_qts.txt | head -5
