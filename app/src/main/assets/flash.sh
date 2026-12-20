IMG="__IMG__"
DEV="__DEV__"
BAK="__BAK__"
fail() { echo "ERROR: $1"; exit 1; }
[ -f "$IMG" ] || fail "image file not found"
[ -e "$DEV" ] || fail "partition node not found"
MAGIC=$(head -c 4 "$IMG" | od -An -tx1 | tr -d ' \n')
[ "$MAGIC" = "3aff26ed" ] && fail "sparse image not supported (convert with simg2img first)"
ISZ=$(stat -c %s "$IMG")
PSZ=$(blockdev --getsize64 "$DEV" 2>/dev/null)
if [ -z "$PSZ" ]; then
  B=$(basename $(readlink -f "$DEV"))
  PSZ=$(( $(cat /sys/class/block/$B/size) * 512 ))
fi
echo "image=$ISZ partition=$PSZ"
[ "$ISZ" -gt 0 ] || fail "empty image"
[ "$ISZ" -le "$PSZ" ] || fail "image is larger than the partition"
mkdir -p "$(dirname "$BAK")"
dd if="$DEV" of="$BAK" bs=1M 2>/dev/null
BSZ=$(stat -c %s "$BAK" 2>/dev/null)
[ "$BSZ" = "$PSZ" ] || { rm -f "$BAK"; fail "backup failed (storage full?) - nothing was flashed"; }
echo "backup ok: $BAK"
dd if="$IMG" of="$DEV" bs=1M 2>/dev/null
sync
A=$(md5sum "$IMG" | cut -d' ' -f1)
V=$(head -c "$ISZ" "$DEV" | md5sum | cut -d' ' -f1)
if [ "$A" = "$V" ]; then
  echo "FLASH OK (verified)"
else
  echo "VERIFY FAILED - restoring backup"
  dd if="$BAK" of="$DEV" bs=1M 2>/dev/null
  sync
  fail "verification failed; backup restored"
fi
