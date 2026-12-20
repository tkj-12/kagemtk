DEV="__DEV__"
BAK="__BAK__"
[ -e "$DEV" ] || { echo "ERROR: partition node not found"; exit 1; }
PSZ=$(blockdev --getsize64 "$DEV" 2>/dev/null)
mkdir -p "$(dirname "$BAK")"
dd if="$DEV" of="$BAK" bs=1M 2>/dev/null
BSZ=$(stat -c %s "$BAK" 2>/dev/null)
if [ -n "$PSZ" ] && [ "$BSZ" != "$PSZ" ]; then
  rm -f "$BAK"
  echo "ERROR: backup incomplete (storage full?)"
  exit 1
fi
echo "backup ok: $BAK ($BSZ bytes)"
