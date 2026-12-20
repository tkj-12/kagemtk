for d in /data/data/*/cache /data/data/*/code_cache /data/user_de/0/*/cache /data/user_de/0/*/code_cache /sdcard/Android/data/*/cache; do
  [ -d "$d" ] && rm -rf "$d"/* 2>/dev/null
done
sync
echo "all app caches cleared"
